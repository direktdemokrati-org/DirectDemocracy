import re
from datetime import datetime

#This is some chatgpt code for digging through json response and looking for document-ids.
#For some reason they can be in unpredictable places

DOC_PATTERNS = [
    re.compile(r'\b(A|B)10-(\d{4})/(\d{4})\b')           # A10-0027/2024, B10-0058/2025
]

def _norm(code: str) -> str | None:
    code = code.replace('\u00a0', ' ').strip()

    # A- or B- already hyphenated (optionally with -AM-x)
    if re.fullmatch(r'(A|B)-10-\d{4}-\d{4}(?:-AM-\d+)?', code):
        return code

    # A10-0027/2024 -> A-10-2024-0027
    m = re.fullmatch(r'([AB])10-(\d{4})/(\d{4})', code)
    if m:
        return f'{m.group(1)}-10-{m.group(3)}-{m.group(2)}'

    return None

def create_url(slug: str, lang='EN', ext='pdf') -> str:
    return f'https://www.europarl.europa.eu/doceo/document/{slug}_{lang}.{ext}'

def _strip_am_suffix(slug: str) -> str:
    return re.sub(r'-AM-\d+[A-Z]*$', '', slug)

def _allowed_slug(s: str) -> bool:
    return isinstance(s, str) and s.startswith(('A-10-','B-10-','RC-10-','RC-A-10-','RC-B-10-'))

def extract_doc_slugs_from_dec(dec: dict) -> list[str]:
    slugs: set[str] = set()

    # 1) ELI doc IRIs → only A/B/RC; skip vote-item/split etc; strip AM suffix
    for key in ('decided_on_a_realization_of', 'recorded_in_a_realization_of'):
        for iri in dec.get(key, []) or []:
            if isinstance(iri, str) and iri.startswith('eli/dl/doc/'):
                slug = iri.split('eli/dl/doc/', 1)[1]
                if any(bad in slug for bad in ('VOT-ITM', 'SPLIT', 'PV-', 'OJ-', 'OJQ-')):
                    continue
                slug = _strip_am_suffix(slug)
                if _allowed_slug(slug):
                    slugs.add(slug)

    # 2) scan text fields; normalize; keep only A/B/RC; strip AM suffix
    for key in ('activity_label', 'referenceText', 'headingLabel'):
        m = dec.get(key) or {}
        if isinstance(m, dict):
            for txt in m.values():
                if not isinstance(txt, str):
                    continue
                t = txt.replace('\n', ' ')
                for pat in DOC_PATTERNS:
                    for mm in pat.finditer(t):
                        normed = _norm(mm.group(0))
                        if normed:
                            slugs.add(_strip_am_suffix(normed))

    return list(slugs)

def best_doceo_url(dec: dict) -> str | None:
    slugs = [s for s in extract_doc_slugs_from_dec(dec) if s]
    if not slugs:
        return None

    # prefer main A-/B- works over RC
    def score(s: str) -> int:
        return 0 if s.startswith(('A-10-','B-10-')) else 1

    slugs = sorted(set(slugs), key=score)
    base = _strip_am_suffix(slugs[0])
    return create_url(base)


def compare_date(date_str: str) -> int:
    """
    Compare a date/datetime string to today's date.
    Works with both 'YYYY-MM-DD' and full ISO formats like '2025-10-23T23:00:00+02:00'.
    Returns:
        -1 if the date is in the past
         0 if the date is today
         1 if the date is in the future
    """
    today = datetime.today().date()
    
    # Parse flexibly — try full ISO first, fall back to date-only if needed
    try:
        given_dt = datetime.fromisoformat(date_str)
        given_date = given_dt.date()
    except ValueError:
        # Fallback for simple YYYY-MM-DD
        given_date = datetime.strptime(date_str, "%Y-%m-%d").date()
    
    if given_date < today:
        return -1
    elif given_date > today:
        return 1
    else:
        return 0