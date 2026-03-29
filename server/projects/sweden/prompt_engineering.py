#!/usr/bin/python -tt
# -*- coding: utf-8 -*-
import logging
import requests
import pdfplumber
from io import BytesIO
import time
from . import db
from dotenv import dotenv_values
from reportlab.lib.pagesizes import A4
from reportlab.platypus import SimpleDocTemplate, Paragraph, Spacer
from reportlab.lib.styles import getSampleStyleSheet
import re
import math
from typing import List, Dict, Tuple, Optional
from openai import OpenAI
import json
import sys

_SENT_SPLIT_RE = re.compile(r'([.!?])\s+')

def clean_text(text: str) -> str:
    # Ersätt <br> och <BR> med radbrytning
    text = re.sub(r"<br\s*/?>", "\n", text, flags=re.IGNORECASE)

    # Ta bort alla övriga HTML-taggar (men behåll länktexten)
    text = re.sub(r"<a [^>]+>(.*?)</a>", r"\1", text)  # behåll bara länktiteln
    text = re.sub(r"<[^>]+>", "", text)  # ta bort övriga taggar

    return text

def save_prompt_as_pdf(prompt_text, filename="prompt_output.pdf"):
    """
    Sparar en lång prompttext som PDF-fil, rensar bort HTML så att ReportLab inte kraschar.
    """
    doc = SimpleDocTemplate(filename, pagesize=A4)
    styles = getSampleStyleSheet()
    story = []

    for line in prompt_text.split("\n"):
        clean_line = clean_text(line).strip()
        if not clean_line:
            continue
        story.append(Paragraph(clean_line, styles["Normal"]))
        story.append(Spacer(1, 6))  # lite luft mellan raderna

    doc.build(story)


def truncate_nicely(txt: str, max_chars: int):
    """
    Truncate text at max_chars, preferably on a sentence boundary.
    Returns (truncated_text, kept_length, dropped_length).
    """
    orig_len = len(txt)
    if orig_len <= max_chars:
        return txt, orig_len, 0

    snippet = txt[:max_chars]

    parts = _SENT_SPLIT_RE.split(snippet)
    out = ""
    for i in range(0, len(parts), 2):
        s = parts[i]
        punct = parts[i+1] if i+1 < len(parts) else ""
        candidate = (out + s + punct).strip()
        if len(candidate) > max_chars:
            break
        out = candidate

    if not out:
        out = snippet

    kept = len(out)
    dropped = orig_len - kept
    return out, kept, dropped


def allocate_budget(lengths: dict[str, int], weights: dict[str, float], total_budget: int) -> dict[str, int]:
    """
    Allocate character caps per section given:
      - lengths: actual available characters per section
      - weights: target proportions (bias)
      - total_budget: characters left for all sections combined

    Returns integer caps per section summing to <= total_budget, using an
    iterative 'cap + redistribute surplus by weights' scheme.
    """
    keys = list(lengths.keys())
    # Normalize weights (in case they don’t sum to 1)
    w_sum = sum(weights[k] for k in keys)
    w = {k: (weights[k] / w_sum) for k in keys}

    # Initial caps by target proportions
    caps = {k: total_budget * w[k] for k in keys}

    # Iterate: cap at supply, collect surplus, redistribute by weights among non-frozen
    for _ in range(10):  # usually converges in 1–3 rounds
        surplus = 0.0
        active = []
        for k in keys:
            if lengths[k] <= caps[k]:
                surplus += caps[k] - lengths[k]
                caps[k] = float(lengths[k])  # freeze at supply
            else:
                active.append(k)

        if surplus <= 1e-6 or not active:
            break

        # redistribute surplus by target weights among active only
        w_active_sum = sum(w[k] for k in active)
        if w_active_sum == 0:
            break
        for k in active:
            caps[k] += surplus * (w[k] / w_active_sum)

    # Final integer caps; ensure we don’t exceed total_budget by rounding
    int_caps = {k: int(caps[k]) for k in keys}
    # fix rounding drift
    drift = total_budget - sum(int_caps.values())
    if drift != 0:
        # adjust the largest-weight sections first if positive drift, or reduce from them if negative
        order = sorted(keys, key=lambda k: weights[k], reverse=True)
        i = 0
        while drift != 0 and i < len(order):
            k = order[i]
            step = 1 if drift > 0 else -1
            # only adjust if it won’t exceed supply / go below zero
            if 0 <= int_caps[k] + step <= lengths[k]:
                int_caps[k] += step
                drift -= step
            else:
                i += 1
                continue
            if int_caps[k] in (0, lengths[k]):
                i += 1
    return int_caps


def generate_prompt(
    betankande_human_id: str,
    betankande_url: str,
    motioner_urls: List[str],
    prop_urls: List[str],
    motioner_human_ids: List[str],
    prop_human_ids: List[str],
    forslags: List[str],
    *,
    max_chars: int = 120_000,
    target_weights: Optional[Dict[str, float]] = None,
    include_pdf_path: Optional[str] = None,  # if set, saves prompt to this PDF path
) -> Tuple[str, Dict]:

    if target_weights is None:
        target_weights = {
            "bet": 0.40,
            "mot": 0.20,
            "prop": 0.35,
            "forslag": 0.05,
        }

    # 1) Fetch sources
    bet_text = get_betankande_text(betankande_url)

    motion_texts = []
    for u in motioner_urls or []:
        try:
            motion_texts.append(get_motion_text(u))
        except Exception as e:
            logging.warning("Kunde inte extrahera motion %s: %s", u, e)
            return

    prop_texts = []
    for u in prop_urls or []:
        try:
            prop_texts.append(get_proposition_text(u))
        except Exception as e:
            logging.warning("Kunde inte extrahera proposition %s: %s", u, e)
            return

    forslag_text = clean_text("\n".join(forslags or []))

    # 2) Instructions — ask model to cite by human IDs
    instructions = (
        "INSTRUKTIONER\n"
        "Du är en expert på svensk lagstiftning och förvaltningsrätt. Sammanfatta underlaget enligt nedan. Skriv så att de flesta medborgare kan förstå sammanfattningen, använd inte onödigt svåra ord om det inte är nödvändigt. \n\n"
        "LEVERANSFORMAT (HTML-struktur):\n"
        "- <h1>Kort sammanfattning</h1> + brödtext <p>\n"
        "- <h2>Vilket eller vilka förslag läggs fram?</h2> + brödtext (= 1 förslag) eller punktlista (> 1 förslag) <p>\n"
        "- <h2>Bakgrund och motivation</h2> + brödtext <p>\n"
        "- <h2>Vilka motargument presenteras?</h2> + brödtext eller punktlista <p>\n"
        "- <interest-score>X</interest-score> där X är ett heltal 1-10\n\n"
        "KRITERIER:\n"
        "- 200-300 ord totalt (inkl. sammanfattningen). Varje svar behöver inte vara ungefär lika långt.\n"
        "- Hänvisa till en källa från betänkandet om det är lämpligt,"
        f"(t.ex. \"{betankande_human_id}\", \"Motion 2024/25:xxxx\" eller \"Proposition 2024/25:xxx\").\n"
        "- Anpassa inte sammanfattningen till huruvida utskottet föreslår att anta eller avslå förslagen."
        "Även om utskottet vill avslå ett yrkande så ska du förkla vad yrkandet innebär." 
        "Du kan nämna i den korta sammanfattningen att utskottet avslår, men ändra inte resten av sammanfattningen. \n"
        "- Lägg inte till någon extra information utöver dessa 4 sektioner och interest-score.\n"
        " - <interest-score>X</interest-score> där X är ett heltal 1–10.\n\n"
        "VIKTIGHETSBEDÖMNING:\n"
        "Betyget ska spegla hur sannolikt det är att en användare på hemsidan är intresserad och vill rösta"
        "på något av förslagen i betänkandet.\n"
        "En användare kan antas vara extra intresserad om betänkandet innebär en stor samhällsförändring"
        "eller ifall det rör ett kontroversiellt och omdebatterat ämne.\n"
        "De flesta betänkanden är avancerade, svåra att förstå och innebär ingen stor förändring, så de flesta kommer ha ett lågt interest score. \n"
        "Utgå ifrån att ungefär 70% har interest-score 1-3, 25% har 4-7 och 5% har 8-10. Gör en enskild och opartisk "
        "bedömning av interest-score utifrån texten i varje betänkande. \n"
        "=== KÄLLOR === \n"
        "Använd endast innehåll i källorna som underlag för sammanfattningen.\n"
    )

    # 3) Build full annexes (use human IDs as headers)
    # Betänkande
    bilaga_bet_full = f"=== {betankande_human_id} ({betankande_url}) ===\n{bet_text}"

    # Motioner
    if motion_texts:
        # Guard against length mismatches
        mot_pairs = []
        for i, (u, t) in enumerate(zip(motioner_urls or [], motion_texts)):
            mid = motioner_human_ids[i] if i < len(motioner_human_ids) else f"Motion #{i+1}"
            mot_pairs.append(f"[{mid}] ({u})\n{t}")
        bilaga_mot_full = "=== MOTIONER ===\n" + "\n\n".join(mot_pairs)
    else:
        bilaga_mot_full = "=== MOTIONER ===\n[Inga motioner]"

    # Propositioner
    if prop_texts:
        prop_pairs = []
        for i, (u, t) in enumerate(zip(prop_urls or [], prop_texts)):
            pid = prop_human_ids[i] if i < len(prop_human_ids) else f"Proposition #{i+1}"
            prop_pairs.append(f"[{pid}] ({u})\n{t}")
        bilaga_prop_full = "=== PROPOSITIONER ===\n" + "\n\n".join(prop_pairs)
    else:
        bilaga_prop_full = "=== PROPOSITIONER ===\n[Inga propositioner]"

    # Förslagstitlar
    bilaga_f_full = f"=== FÖRSLAGSTITLAR ===\n{forslag_text or '[Inga förslagstitlar]'}"

    sections_full = {
        "bet": bilaga_bet_full,
        "mot": bilaga_mot_full,
        "prop": bilaga_prop_full,
        "forslag": bilaga_f_full,
    }
    lengths = {k: len(v) for k, v in sections_full.items()}

    # 4) Fit / truncate
    header_overhead = len("\n\n=== KÄLLOR ===\n") + 150
    if len(instructions) + sum(lengths.values()) + header_overhead <= max_chars:
        bilaga_bet, bet_kept, bet_dropped = sections_full["bet"], lengths["bet"], 0
        bilaga_mot, mot_kept, mot_dropped = sections_full["mot"], lengths["mot"], 0
        bilaga_prop, prop_kept, prop_dropped = sections_full["prop"], lengths["prop"], 0
        bilaga_forslag, f_kept, f_dropped = sections_full["forslag"], lengths["forslag"], 0
        caps_used = {k: lengths[k] for k in lengths}
    else:
        remaining = max_chars - len(instructions) - header_overhead
        remaining = max(5_000, remaining)

        caps = allocate_budget(lengths, target_weights, remaining)

        bilaga_bet, bet_kept, bet_dropped = truncate_nicely(sections_full["bet"], caps["bet"])
        bilaga_mot, mot_kept, mot_dropped = truncate_nicely(sections_full["mot"], caps["mot"])
        bilaga_prop, prop_kept, prop_dropped = truncate_nicely(sections_full["prop"], caps["prop"])
        bilaga_forslag, f_kept, f_dropped = truncate_nicely(sections_full["forslag"], caps["forslag"])
        caps_used = caps

    # 6) Assemble final prompt
    prompt = (
        f"{instructions}\n\n"
        f"{bilaga_bet}\n\n"
        f"{bilaga_mot}\n\n"
        f"{bilaga_prop}\n\n"
        f"{bilaga_forslag}\n"
    )

    # 7) Stats
    motion_sources = []
    for i, txt in enumerate(motion_texts):
        motion_sources.append({
            "human_id": motioner_human_ids[i] if i < len(motioner_human_ids) else None,
            "url": motioner_urls[i] if i < len(motioner_urls) else None,
        })

    prop_sources = []
    for i, txt in enumerate(prop_texts):
        prop_sources.append({
            "human_id": prop_human_ids[i] if i < len(prop_human_ids) else None,
            "url": prop_urls[i] if i < len(prop_urls) else None,
        })

    stats = {
        "total_chars": len(prompt),
        "cap": max_chars,
        "caps": caps_used,
        "sections": {
            "betankande": {"kept": bet_kept, "dropped": bet_dropped, "available": lengths["bet"]},
            "motioner": {"kept": mot_kept, "dropped": mot_dropped, "available": lengths["mot"]},
            "propositioner": {"kept": prop_kept, "dropped": prop_dropped, "available": lengths["prop"]},
            "forslag": {"kept": f_kept, "dropped": f_dropped, "available": lengths["forslag"]},
        },
        "sources": {
            "betankande": {"human_id": betankande_human_id, "url": betankande_url},
            "motioner": motion_sources,
            "propositioner": prop_sources,
            "forslag_count": len(forslags or []),
        }
    }

    if include_pdf_path and callable(save_prompt_as_pdf):
        try:
            save_prompt_as_pdf(prompt, include_pdf_path)
            stats["saved_pdf"] = include_pdf_path
        except Exception as e:
            stats["saved_pdf_error"] = str(e)

    return prompt, stats


def get_betankande_text(bet_url):
    r = requests.get(bet_url, verify=True)
    with pdfplumber.open(BytesIO(r.content)) as pdf:
        text = "\n".join(page.extract_text() or "" for page in pdf.pages)
    return text

def get_motion_text(motion_url):
    r = requests.get(motion_url, verify=True)
    with pdfplumber.open(BytesIO(r.content)) as pdf:
        text = "\n".join(page.extract_text() or "" for page in pdf.pages)
    return text


def get_proposition_text(prop_url):
    r = requests.get(prop_url, verify=True)
    with pdfplumber.open(BytesIO(r.content)) as pdf:
        text = "\n".join(page.extract_text() or "" for page in pdf.pages)

    return text


def prompt_openai(
        prompt: str,
        model: str
):
    client = OpenAI(api_key=dotenv.get("OPENAI_API_KEY"))

    # 3) Call the Responses API
    response = client.responses.create(
        model=model,
        input=prompt,
        max_output_tokens=20000 
    )

    # 4) Extract output text
    summary_text = response.output_text

    # 5) Collect token usage (for cost calculation)
    usage = getattr(response, "usage", None)
    token_stats = {}
    if usage:
        token_stats = {
            "input_tokens": usage.input_tokens,
            "output_tokens": usage.output_tokens,
            "total_tokens": usage.total_tokens
        }

    return summary_text, token_stats


#Looks in database for upcoming betankande with no associated summariazation. Waits until it has found a few to use the batch-api for better prices
#and then generates summariazation
def generate_summary(conn, betank):
    return_values = []
    betank_info = db.get_information_about_betank(conn, betank["id"])
    if betank_info["ai_summary_count"] > 0:
        #We already have summary
        return None

    betankanden_url = "https://data.riksdagen.se/dokument/" + betank["id"] + ".pdf"
    motioner_urls = ["https://data.riksdagen.se/dokument/" + motion_id + ".pdf" for motion_id in betank_info["motion_ids"]]
    motioner_human_ids = ["Motion " + human_id for human_id in betank_info["motioner_human_ids"]]
    propositioner_human_ids = ["Proposition " + human_id for human_id in betank_info["propositioner_human_ids"]]

    prop_urls = ["https://data.riksdagen.se/dokument/" + prop_id + ".pdf" for prop_id in betank_info["prop_ids"]]
    prompt, stats = generate_prompt(
        betankande_human_id="Betänkande " + betank["human_id"],
        betankande_url=betankanden_url,
        motioner_urls=motioner_urls,
        prop_urls=prop_urls,
        motioner_human_ids=motioner_human_ids,
        prop_human_ids=propositioner_human_ids,
        forslags=betank_info["forslag_titles"],
        max_chars=150_000,
    )
    return [betank["id"], prompt, stats]
    
if __name__ == "__main__":
    from projects.logging_setup import setup_logging
    setup_logging()
    dotenv = dotenv_values("../.env")
    
    config = {
        'user': dotenv.get("DB_USER"),
        'password': dotenv.get("DB_PASSWORD"),
        'host': dotenv.get("DB_HOST"),
        'port': int(dotenv.get("DB_PORT")),
        'database': dotenv.get("DB_NAME"),
        'charset':"utf8mb4"
    }
    conn = db.connect(config)
    number_of_args = len(sys.argv)
    betankanden = []
    if number_of_args == 1:
        betankanden = db.find_upcoming_betanks_without_summary(conn)
    else: 
        for i in range(1, len(sys.argv), 2):
            betankanden.append({"id": sys.argv[i], "human_id": sys.argv[i+1]})

    logging.info("Betankanden: %s", betankanden)

    for betankande in betankanden:
        summary_info = generate_summary(conn, betankande)
        if summary_info == None:
            continue

        betank_id, prompt, stats = summary_info[0], summary_info[1], summary_info[2]
        model = "gpt-5"
        logging.info("Generating summary for %s", betankande["human_id"])
        summary, token_stats = prompt_openai(prompt, model)
        logging.info("Got summary with length %d", len(summary))
        db.insert_summary(conn, summary, betank_id, prompt[:1000], model, json.dumps(stats), json.dumps(token_stats))

    conn.close()
    logging.info("Finished prompt engineering")
    
    #get_betankande_text("https://data.riksdagen.se/dokument/hc01ubu20.pdf")