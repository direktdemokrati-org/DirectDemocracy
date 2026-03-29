import logging
import re
import traceback
import os
import requests
from datetime import datetime

from . import utils
from dotenv import dotenv_values
from . import db as eu_db

BASE = "https://data.europarl.europa.eu/api/v2"
HDRS = {"accept": "application/ld+json", "User-Agent": "hemlig-direktdemokrati-dev-1.0.0"}
offset_file = os.environ.get("OFFSET_EU_FILE", "/scripts/offset-eu.txt")

def write_checkpoint(year, offset):
    try:
        with open(offset_file, "w") as f:
            f.write(str(year) + ":" + str(offset))
    except Exception:
        pass

def is_real(dec_title, part):
    dec_title_str = None
    if isinstance(dec_title, dict):
        dec_title_str = dec_title.get("en") or " / ".join(dec_title.values()) or "No title"
    else:
        dec_title_str = str(dec_title) or "No title"

    # Similar safe str for others
    part_str = str(part).lower()

    # Negative filter: exclude amendment-level or procedural part labels that
    # should never be stored as a top-level proposal.
    if re.match(r"^article\s+\d", part_str):
        return False
    if "request for referral" in part_str or "referral back" in part_str:
        return False

    # Positive filter: is this a "real" final/impactful vote?
    real_keywords = [
        "as a whole", "ensemble du texte", "whole", "entire text", "l'ensemble",
        "commission proposal", "council decision", "draft legislative act",
        "provisional agreement", "proposal for a decision", "final vote",
        "approval without vote", "renvoi", "rejection",
        "proposition de rejet", "draft council decision", "motion for a resolution (as a whole)",
        "motion for a resolution"
    ]
    real = any(
        kw in dec_title_str.lower() or kw in part_str
        for kw in real_keywords
    )

    return real

def parse_upcoming_proposal(mid):
    out = []

    vr = requests.get(
        f"{BASE}/meetings/{mid}/foreseen-activities",
        params={"format": "application/ld+json", "limit": 500},
        headers=HDRS,
    )
    try:
        items = vr.json().get("data", [])
    except Exception:
        return out

    for item in items:
        # title in EN, or first available lang
        lbl = item.get("activity_label", {})
        group_id = item.get("activity_id")
        title = lbl.get("en") or (next(iter(lbl.values()), None) if isinstance(lbl, dict) else None)

        had_type = item.get('had_activity_type', '')
        non_proposal_types = [
            'def/ep-activities/MEETING_PART',      # Generic plenary sessions
        ]

        if had_type in non_proposal_types:
            continue

        slugs = []
        for iri in item.get("based_on_a_realization_of") or []:
            if isinstance(iri, str) and iri.startswith("eli/dl/doc/"):
                doc_id=iri.split("eli/dl/doc/", 1)[1]
                if doc_id[0] == 'A' or doc_id == 'B':
                    slugs.append(doc_id)


        def pref(s):
            if s.startswith("A-10-"):  return (0, s)
            if s.startswith("B-10-"):  return (1, s)
            return (9, s)

        doc_url = None
        if slugs:
            slug = sorted(slugs, key=pref)[0]
            doc_url = f"https://www.europarl.europa.eu/doceo/document/{slug}_EN.pdf"

        if doc_url != None:
            logging.debug("Inserting upcoming title=%s", title)
            out.append({
                "betankande_id": group_id,
                "doc_url": doc_url,
                "title": title,
                "part_label": None,
                "dec_id": item.get("activity_id"),
                "method": item.get("decision_method", None)
            })
    return out

def parse_finished_proposal(vr, mid, year, offset):
    vote_activities = vr.json().get("data", [])
    logging.info("%d vote activity groups found for %s", len(vote_activities), mid)

    for activity in vote_activities:
        title = activity.get("activity_label", {}).get("en", None)
        if title == None:
            title = activity.get("activity_label", {}).get("mul", None)
            if title == None:
                logging.warning("No english activity label for activity in %s, skipping", mid)
                continue
            try:
                # TODO: it seems english is always at index 1 but who knows?
                title = title.split("-")[1]
            except Exception:
                logging.warning("Could not split mul title, continuing anyway. title=%s", title)

        activity_id = activity.get("id")
        activity_id = activity_id.split("/")[-1] # Cleaner presentation
        activity_date = activity.get("activity_date")
        doc_url = utils.best_doceo_url(activity)
        logging.debug("Activity ID: %s date: %s title: %s", activity_id, activity_date, title)
        # 2. Follow consists_of to get REAL decisions (this is where method/outcome live)
        decision_ids = activity.get("consists_of", [])
        parts = []
        headings = []
        titles = []
        for dec_id in decision_ids:
            # Fetch individual decision
            dec_id = dec_id.split('/')[-1]
            dec_url = f"{BASE}/meetings/{mid}/decisions/{dec_id}?format=application/ld+json"
            dec_resp = requests.get(dec_url, headers=HDRS)

            if dec_resp.status_code == 200:
                dec = dec_resp.json()

                if isinstance(dec, dict) and "data" in dec:
                    dec = dec["data"][0] if dec["data"] else {}
                dec_title   = dec.get("activity_label", {}).get("en", dec.get("activity_label", "No dec title"))
                heading_label   = dec.get("headingLabel", {}).get("en", "No heading label")
                method      = dec.get("decision_method", None)
                outcome     = dec.get("decision_outcome", None)
                part        = dec.get("referenceText", {}).get("en", "")
                votes_for   = dec.get("number_of_votes_favor")
                votes_against = dec.get("number_of_votes_against")
                votes_abstentions = dec.get("number_of_votes_abstention")

                # MEP vote lists
                meps_for = dec.get("had_voter_favor", [])
                meps_against = dec.get("had_voter_against", [])
                meps_abstention = dec.get("had_voter_abstention", [])

                doc_url = utils.best_doceo_url(dec)
                if not is_real(dec_title, part):
                    continue
                if method != None and outcome != None and activity_date != None:
                    method = method.split("/")[-1] # Cleaner presentation
                    outcome = outcome.split("/")[-1] # Cleaner presentation
                    prop = {
                        "vote_id": dec_id,
                        "betankande_id": activity_id,
                        "title": title,
                        "method": method,
                        "outcome": outcome,
                        "doc_url": doc_url,
                        "part_label": part,
                        "date": activity_date,
                        "votes_for": votes_for,
                        "votes_against": votes_against,
                        "votes_abstentions": votes_abstentions,
                        "meeting_id": mid,
                    }
                    eu_db.insert_proposal(conn, prop)
                    eu_db.insert_parliament_member_votes(conn, dec_id, meps_for, meps_against, meps_abstention)
                    handle_finished(conn, prop)

            elif dec_resp.status_code == 404:
                logging.debug("404 on decision %s — probably not published or wrong ID format", dec_id)
            elif dec_resp.status_code == 403:
                logging.warning("403 on meeting %s, writing checkpoint and stopping", mid)
                write_checkpoint(year, offset)
                return False
            else:
                logging.warning("Unexpected status %d on decision %s", dec_resp.status_code, dec_id)

        eu_db.deduplicate_group_id(conn, activity_id)

    return True


# Called when the voting has happened in parliament
def handle_finished(conn, prop):
    # Find corresponding upcoming proposals which no longer are upcoming
    upcoming_proposals = eu_db.find_upcoming(conn, prop["title"], doc_url=prop.get("doc_url"), activity_date=prop.get("date"))
    logging.debug("Found %d upcoming proposals to move for %s", len(upcoming_proposals), prop.get("betankande_id"))
    for upcoming_prop in upcoming_proposals:
        # Move votes and delete upcoming proposal (it's no longer upcoming)
        eu_db.move_user_votes_to_finished_proposal(conn, upcoming_prop[1], prop["betankande_id"])
        eu_db.delete_proposal(conn, upcoming_prop[1])


PARTY_CACHE = {}

def fetch_meps(conn, start_offset=0):
    offset = start_offset
    limit = 50
    total_fetched = 0
    # NOTE: parliamentary_term needs to be updated every ~ 4 years
    while True:
        mr = requests.get(
            f"{BASE}/meps",
            params={
                "parliamentary-term": 10,
                "format": "application/ld+json",
                "offset": offset,
                "limit": limit
            },
            headers=HDRS,
        )

        if mr.status_code == 204:
            # No more content
            break

        items = None
        try:
            items = mr.json().get("data", [])
        except Exception:
            break

        if not items:
            break

        for mep in items:
            mep_id = mep.get("id").split("/")[1]

            # https://data.europarl.europa.eu/api/v2/meps/198490?format=application%2Fld%2Bjson
            mep_req = requests.get(
                f"{BASE}/meps/{mep_id}?format=application%2Fld%2Bjson",
                params={"format": "application/ld+json", "limit": 5},
                headers=HDRS,
            )
            if mep_req.status_code == 403:
                # Not authorized -> stop
                return

            mep_data = None
            try:
                mep_data = mep_req.json().get("data", {})[0]
            except Exception:
                logging.warning("Could not find MEP with id %s", mep_id)
                continue
            gender = mep_data.get("hasGender", None)
            if gender == None:
                logging.warning("MEP %s has no gender field, skipping", mep_id)
                continue

            gender = gender.split("/")[-1]
            name = mep_data.get("label", None)
            birthday = mep_data.get("bday", None)
            profile_pic = mep_data.get("img", None)
            country = None
            national_party_id = None
            eu_group_id = None

            for m in mep_data.get("hasMembership", []):
                role = m.get("role")
                org = m.get("organization")
                cls = m.get("membershipClassification")

                if role == "def/ep-roles/MEMBER_PARLIAMENT":
                    reps = m.get("represents", [])
                    if reps:
                        country = reps[0].split("/")[-1]

                if cls == "def/ep-entities/NATIONAL_POLITICAL_GROUP":
                    national_party_id = org

                if cls == "def/ep-entities/EU_POLITICAL_GROUP":
                    eu_group_id = org

            eu_group = fetch_party(eu_group_id) or {}
            national_party = fetch_party(national_party_id) or {}
            eu_db.insert_parliament_member(conn, {
                "mep_id": mep_id,
                "name": name,
                "gender": gender,
                "country": country,
                "bday": birthday,
                "eu_party": eu_group.get("party", None),
                "eu_party_abbr": eu_group.get("party_abbr", None),
                "country_party": national_party.get("party", None),
                "country_party_abbr": national_party.get("party_abbr", None),
                "profile_pic_url": profile_pic,
            })

        total_fetched += len(items)
        offset += limit
        logging.info("Fetched %d MEPs so far...", total_fetched)

    logging.info("Finished fetching MEPs. Total: %d", total_fetched)

def fetch_party(party_id):
    # For national party and EU party
    party_id = party_id.split("/")[1]  # e.g org/7038 -> 7038

    if party_id in PARTY_CACHE:
        return PARTY_CACHE[party_id]

    mr = requests.get(
        f"{BASE}/corporate-bodies/{party_id}",
        params={"format": "application/ld+json"},
        headers=HDRS,
    )
    items = None
    try:
        items = mr.json().get("data", [])[0]
    except Exception:
        return

    party_abbr = items.get("altLabel", {}).get("en", None)
    party = items.get("prefLabel", {}).get("en", None)
    result = {
        "party": party,
        "party_abbr": party_abbr,
    }
    PARTY_CACHE[party_id] = result
    return result


def fetch_proposals(conn):
    offset = 0
    year = 2025
    try:
        with open(offset_file, "r") as f:
            line = f.readline()
            parts = line.split(":")
            offset = int(parts[1].strip())
            year = int(parts[0].strip())
    except Exception as e:
        pass

    logging.info("Resuming from year=%d offset=%d", year, offset)

    # Re-check any meetings that still have unresolved upcoming proposals
    pending_mids = eu_db.get_pending_meeting_ids(conn)
    logging.info("Re-checking %d pending meeting(s) for vote results", len(pending_mids))
    for mid in pending_mids:
        vr = requests.get(
            f"{BASE}/meetings/{mid}/vote-results",
            params={"format": "application/ld+json", "limit": 500},
            headers=HDRS,
        )
        if vr.status_code == 200:
            logging.info("%s now has results, processing...", mid)
            try:
                parse_finished_proposal(vr, mid, year, offset)
            except Exception as e:
                logging.error("Failed to parse %s: %s", mid, e)
                logging.debug(traceback.format_exc())
        elif vr.status_code == 403:
            logging.warning("403 on %s, writing checkpoint and stopping", mid)
            write_checkpoint(year, offset)
            return
        else:
            logging.debug("%s still no results (status %d), will retry next run", mid, vr.status_code)

    current_year = datetime.now().year
    limit = 1
    while True:
        resp = requests.get(
            f"{BASE}/meetings",
            params={
                "year": year,
                "had_activity_type": "PLENARY_SITTING",
                "limit": limit,
                "offset": offset,
                "format": "application/ld+json"
            },
            headers=HDRS,
        )

        if resp.status_code == 204:
            # "No content": check if it's time to increment year
            if current_year > year:
                logging.info("No more meetings in year=%d, advancing to %d", year, year + 1)
                year += 1
                offset = 0
                continue
            else:
                logging.info("No more meetings at year=%d offset=%d and already current year — stopping", year, offset)
                return

        if resp.status_code == 403:
            logging.warning("403 on meetings list at year=%d offset=%d — stopping", year, offset)
            return

        try:
            meetings = resp.json().get("data", [])
        except Exception as e:
            # Should not happen, break.
            logging.error("Failed to parse meetings JSON: %s (status=%d, body=%s)", e, resp.status_code, resp.text[:300])
            break

        if not meetings:
            # Everything read already
            break
        nothing_happened = True
        for mtg in meetings:
            mid = mtg.get("activity_id")
            mdate = mtg.get("activity_date")
            logging.debug("Processing meeting %s", mid)
            vr = requests.get(
                f"{BASE}/meetings/{mid}/vote-results",
                params={"format": "application/ld+json", "limit": 500},
                headers=HDRS,
            )
            if vr.status_code == 204:
                # No vote results yet — upcoming or past-with-no-results
                ret_objects = parse_upcoming_proposal(mid)
                for proposal in ret_objects:
                    doc_url = proposal["doc_url"]
                    title = proposal["title"]
                    dec_id = proposal["dec_id"]
                    part = proposal["part_label"]
                    betankande_id = proposal["betankande_id"]
                    if dec_id is not None and title is not None and doc_url is not None:
                        eu_db.insert_proposal(conn, {
                            "vote_id": dec_id,
                            "betankande_id": betankande_id,
                            "title": title,
                            "date": mdate,
                            "method": None,
                            "outcome": None,
                            "doc_url": doc_url,
                            "part_label": part,
                            "votes_for": None,
                            "votes_against": None,
                            "votes_abstentions": None,
                            "meeting_id": mid,
                        })
                        nothing_happened = False
                continue

            elif vr.status_code == 403:
                # "Not authorized"
                write_checkpoint(year, offset)
                return

            elif vr.status_code == 200:
                # Status OK
                try:
                    # Main handling of finished proposal
                    if not parse_finished_proposal(vr, mid, year, offset):
                        # 403 -> stop going
                        return
                    else:
                        nothing_happened = False
                except Exception as e:
                    logging.error("Failed to parse vote results for %s: %s", mid, e)
                    logging.debug(traceback.format_exc())

            elif vr.status_code == 403:
                logging.warning("403 on vote-results for %s, writing checkpoint and stopping", mid)
                write_checkpoint(year, offset)
                return

            else:
                logging.warning("Unexpected status %d on vote-results for %s", vr.status_code, mid)
                logging.warning("Response preview: %s", vr.text[:200])


        offset += limit
        if not nothing_happened:
            write_checkpoint(year, offset)

if __name__ == '__main__':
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
    conn = eu_db.connect(config)

    TOTAL_MEPS = 720
    mep_count = eu_db.get_parliament_member_count(conn)
    logging.info("Current MEP count: %d/%d", mep_count, TOTAL_MEPS)

    if mep_count < TOTAL_MEPS:
        start_offset = max(0, mep_count - 5)
        logging.info("Fetching MEPs starting from offset %d...", start_offset)
        fetch_meps(conn, start_offset)
    else:
        logging.info("All MEPs fetched. Fetching proposals...")
        fetch_proposals(conn)

    logging.info("EU chronjob finished")
