import json
import logging
import mysql.connector
import re
from datetime import date

def connect(config : dict):    
  conn = mysql.connector.connect(
    **config
  )
  return conn


#Returns a title which can be used for comparisons when determining group_id. .tolower(), removes 'the', 'on' etc.
def get_groupid_title(title):
    ignored_phrases = {"motion for a resolution"}
    ignored_words = {"the", "in", "of", "on", "report"}
    title = title.lower()
    title = re.sub(r"[^a-z0-9\s]", "", title)

    for phrase in ignored_phrases:
        pattern = r"\b" + re.escape(phrase) + r"\b"
        #remove the phrase
        title = re.sub(pattern, " ", title)

    title_words = title.split()
    title_words = [word for word in title_words if word not in ignored_words]
    return " ".join(title_words)   


def insert_proposal(conn, p):
    def to_int(v):
        try:
            return int(v) if v not in (None, "") else None
        except:
            return None

    betankande_id = p.get("betankande_id")
    if betankande_id:
        upcoming = 1 if p.get("method") is None else 0
        cursor = conn.cursor()
        cursor.execute(
            """
            INSERT INTO betankande (id, title, date, upcoming, forslag_length, created_at, updated_at)
            VALUES (%s, %s, %s, %s, 1, NOW(), NOW())
            ON DUPLICATE KEY UPDATE
                title = VALUES(title),
                date = VALUES(date),
                upcoming = VALUES(upcoming),
                updated_at = NOW()
            """,
            (betankande_id, p.get("title"), p.get("date"), upcoming),
        )
        cursor.close()
        conn.commit()

    cursor = conn.cursor()
    sql = """
        INSERT INTO proposal
        (vote_id, betankande_id, title, method, outcome, doc_url,
        votes_for, votes_against, votes_abstain, date, extra, created_at, updated_at)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, NOW(), NOW())
        ON DUPLICATE KEY UPDATE
            betankande_id = VALUES(betankande_id),
            title = VALUES(title),
            method = VALUES(method),
            outcome = VALUES(outcome),
            doc_url = VALUES(doc_url),
            votes_for = VALUES(votes_for),
            votes_against = VALUES(votes_against),
            votes_abstain = VALUES(votes_abstain),
            date = VALUES(date),
            extra = VALUES(extra),
            updated_at = IF(
                VALUES(betankande_id) <> betankande_id OR
                VALUES(title) <> title OR
                VALUES(method) <> method OR
                VALUES(outcome) <> outcome OR
                VALUES(doc_url) <> doc_url OR
                VALUES(votes_for) <> votes_for OR
                VALUES(votes_against) <> votes_against OR
                VALUES(votes_abstain) <> votes_abstain,
                NOW(),
                updated_at
            )
    """
    extra = {"partLabel": p.get("part_label")} if p.get("part_label") else None
    vals = (
        p.get("vote_id"),
        p.get("betankande_id"),
        p.get("title"),
        p.get("method"),
        p.get("outcome"),
        p.get("doc_url"),
        to_int(p.get("votes_for")),
        to_int(p.get("votes_against")),
        to_int(p.get("votes_abstentions")),
        p.get("date"),
        json.dumps(extra) if extra else None,
    )
    cursor.execute(sql, vals)
    cursor.close()
    conn.commit()

def get_pending_meeting_ids(conn):
    """Return distinct meeting_ids for proposals that are still upcoming (no outcome yet).
    Derives the meeting ID from betankande_id (e.g. MTG-PL-2026-01-22-DEC-... → MTG-PL-2026-01-22)."""
    import re
    cursor = conn.cursor()
    cursor.execute(
        "SELECT DISTINCT betankande_id FROM proposal WHERE method IS NULL AND moved=0;"
    )
    rows = cursor.fetchall()
    cursor.close()
    meeting_ids = set()
    for (bid,) in rows:
        if bid:
            m = re.match(r'(MTG-PL-\d{4}-\d{2}-\d{2})', bid)
            if m:
                meeting_ids.add(m.group(1))
    return list(meeting_ids)

def insert_parliament_member(conn, mep):
    # Required fields (nullable = false in ParliamentMember.java)
    if not all([mep.get("mep_id"), mep.get("name"), mep.get("gender")]):
        logging.warning("Skipping parliament_member insert - missing required field(s): mep_id=%s name=%s bday=%s gender=%s", mep.get('mep_id'), mep.get('name'), mep.get('bday'), mep.get('gender'))
        return
    cursor = conn.cursor()
    sql = """
        INSERT INTO parliament_member
        (id, name, birth_year, gender, country, group_name, party, profile_pic_url)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
        ON DUPLICATE KEY UPDATE
            name = VALUES(name),
            birth_year = VALUES(birth_year),
            gender = VALUES(gender),
            country = VALUES(country),
            group_name = VALUES(group_name),
            party = VALUES(party),
            profile_pic_url = VALUES(profile_pic_url)
    """
    vals = (
        mep.get("mep_id"),
        mep.get("name"),
        int(mep["bday"][:4]) if mep.get("bday") else None,
        mep.get("gender"),
        mep.get("country"),
        mep.get("eu_party"),
        mep.get("country_party_abbr"),
        mep.get("profile_pic_url"),
    )
    cursor.execute(sql, vals)
    cursor.close()
    conn.commit()

def insert_parliament_member_votes(conn, vote_id, meps_for, meps_against, meps_abstention):
    """Insert parliament member votes for a given vote_id. Each list contains MEP IDs."""
    cursor = conn.cursor()
    sql = """
        INSERT INTO parliament_member_vote (member_id, proposal_id, vote_type)
        VALUES (%s, %s, %s)
        ON DUPLICATE KEY UPDATE vote_type = VALUES(vote_type)
    """

    for mep_id in meps_for:
        mep_id = mep_id.split("/")[-1] if "/" in mep_id else mep_id
        cursor.execute(sql, (mep_id, vote_id, "for"))

    for mep_id in meps_against:
        mep_id = mep_id.split("/")[-1] if "/" in mep_id else mep_id
        cursor.execute(sql, (mep_id, vote_id, "against"))

    for mep_id in meps_abstention:
        mep_id = mep_id.split("/")[-1] if "/" in mep_id else mep_id
        cursor.execute(sql, (mep_id, vote_id, "abstention"))

    cursor.close()
    conn.commit()


#Parameters are from finished proposal
def find_upcoming(conn, title, doc_url=None, activity_date=None):
    import difflib

    # Strategy 1: exact title match (after cleanup)
    title_clean = title.replace("*I", "").replace("*", "").strip()
    cursor = conn.cursor()
    cursor.execute(
        "SELECT * FROM proposal WHERE method IS NULL AND moved=0 AND title=%s;",
        (title_clean,)
    )
    rows = cursor.fetchall()
    cursor.close()
    if rows:
        return rows

    # Strategy 2: match by doc_url (same document, different vote_id)
    if doc_url:
        cursor = conn.cursor()
        cursor.execute(
            "SELECT * FROM proposal WHERE method IS NULL AND moved=0 AND doc_url=%s;",
            (doc_url,)
        )
        rows = cursor.fetchall()
        cursor.close()
        if rows:
            logging.debug("find_upcoming: matched by doc_url=%s", doc_url)
            return rows

    # Strategy 3: fuzzy title match
    # Current proposal schema: id[0], vote_id[1], betankande_id[2], title[3],
    # punkt[4], doc_url[5], votes_for[6], votes_against[7], votes_abstain[8],
    # votes_absent[9], outcome[10], method[11], date[12], ...
    TITLE_IDX = 3
    DATE_IDX = 12
    THRESHOLD = 0.82
    gt = get_groupid_title(title_clean)

    cursor = conn.cursor()
    cursor.execute("SELECT * FROM proposal WHERE method IS NULL AND moved=0;")
    all_upcoming = cursor.fetchall()
    cursor.close()

    # narrow candidates to ±4 days when activity_date is provided
    if activity_date:
        try:
            finished_date = date(int(activity_date[:4]), int(activity_date[5:7]), int(activity_date[8:10]))
            candidates = [
                row for row in all_upcoming
                if row[DATE_IDX] and abs((finished_date - row[DATE_IDX]).days) <= 4
            ]
        except Exception:
            candidates = all_upcoming
        if not candidates:
            candidates = all_upcoming  # fall back to all if date filter removes everything
    else:
        candidates = all_upcoming

    best_match = None
    best_ratio = 0.0
    for row in candidates:
        candidate_gt = get_groupid_title(row[TITLE_IDX] or "")
        ratio = difflib.SequenceMatcher(None, gt, candidate_gt).ratio()
        if ratio > best_ratio:
            best_ratio = ratio
            best_match = row

    if best_match and best_ratio >= THRESHOLD:
        logging.debug("find_upcoming: fuzzy match ratio=%.2f '%s'", best_ratio, best_match[TITLE_IDX])
        return [best_match]

    logging.debug("find_upcoming: no match found for title='%s' gt='%s' best_ratio=%.2f", title_clean, gt, best_ratio)
    return []

#Called after a proposal is finished and votes need to be moved
def move_user_votes_to_finished_proposal(conn, old_id, new_id):
    cursor = conn.cursor()
    cursor.execute("UPDATE user_votes SET proposal_id=%s WHERE proposal_id=%s;", (new_id, old_id))
    cursor.execute("UPDATE category_voting SET proposal_id=%s WHERE proposal_id=%s;", (new_id, old_id))
    cursor.close()
    conn.commit()

    sql1 = "UPDATE proposal SET upcoming_vote_id=%s WHERE vote_id=%s;"
    cursor1 = conn.cursor()
    cursor1.execute(sql1, (old_id, new_id,))
    cursor1.close()
    conn.commit()

def delete_proposal(conn, id):
    cursor = conn.cursor()
    sql = "UPDATE proposal SET moved=1 WHERE vote_id=%s;"
    cursor.execute(sql, (id,))
    cursor.close()
    conn.commit()

# Priority order for part_label when deduplicating proposals with the same group_id.
# Lower value = higher priority. LAPSED outcome is always sorted last.
_PART_LABEL_PRIORITY = [
    (0, ["text as a whole", "ensemble du texte"]),
    (1, ["provisional agreement"]),
    (2, ["motion for a resolution (as a whole)"]),
    (3, ["commission proposal", "draft council decision", "proposal for a decision"]),
    (4, ["draft legislative act"]),
    (5, ["motion for a resolution"]),
]

def _part_label_pri(part_label):
    pl = (part_label or "").lower()
    for pri, keywords in _PART_LABEL_PRIORITY:
        if any(kw in pl for kw in keywords):
            return pri
    return 6

def deduplicate_group_id(conn, group_id):
    """
    For a group_id with multiple finished proposals, keep the most representative one
    and hard-delete the rest (proposal row + mep_vote rows).

    Sort key (ascending = higher priority):
      1. Outcome: ADOPTED < REJECTED < LAPSED
      2. part_label hierarchy (text as a whole > provisional agreement > ...)
      3. Has actual vote counts (votes_for IS NOT NULL) before NULL
    """
    cursor = conn.cursor()
    cursor.execute(
        "SELECT vote_id, JSON_UNQUOTE(JSON_EXTRACT(extra, '$.partLabel')), outcome, votes_for FROM proposal "
        "WHERE betankande_id=%s AND method IS NOT NULL;",
        (group_id,)
    )
    rows = cursor.fetchall()
    cursor.close()

    if len(rows) <= 1:
        return

    def sort_key(row):
        _, part_label, outcome, votes_for = row
        outcome_pri = {"ADOPTED": 0, "REJECTED": 1, "LAPSED": 2}.get(outcome, 3)
        label_pri   = _part_label_pri(part_label)
        no_counts   = 0 if votes_for is not None else 1
        return (outcome_pri, label_pri, no_counts)

    sorted_rows = sorted(rows, key=sort_key)
    winner_id   = sorted_rows[0][0]
    loser_ids   = [row[0] for row in sorted_rows[1:]]

    logging.debug("dedup %s: keeping %s ('%s' / %s), hard-deleting %d duplicate(s)",
                  group_id, winner_id, sorted_rows[0][1], sorted_rows[0][2], len(loser_ids))

    cursor = conn.cursor()
    for vid in loser_ids:
        cursor.execute("DELETE FROM parliament_member_vote WHERE proposal_id=%s;", (vid,))
        cursor.execute("DELETE FROM proposal WHERE vote_id=%s;", (vid,))
    cursor.close()
    conn.commit()

def get_parliament_member_count(conn):
    cursor = conn.cursor()
    cursor.execute("SELECT COUNT(*) FROM parliament_member;")
    count = cursor.fetchone()[0]
    cursor.close()
    return count