import logging
import mysql.connector
import json
from dotenv import dotenv_values
from datetime import datetime
import html
from typing import Dict, List

def connect(config : dict):
  conn = mysql.connector.connect(
    **config
  )
  return conn

def get_information_about_betank(conn, betank_id: str) -> Dict[str, List[str]]:
    """
    Return all prop_id, motion_id, and proposal titles for a given betank_id.

    Structure:
        {
            "prop_ids": [...],
            "motion_ids": [...],
            "forslag_titles": [...]
        }
    """
    cursor = conn.cursor()
     # Proposition IDs linked to the betank
    sql_props = """
        SELECT DISTINCT bp.prop_id, p.prop_human_id
        FROM betank_prop bp
        JOIN proposition p ON bp.prop_id = p.prop_id
        WHERE bp.betank_id = %s
        ORDER BY bp.prop_id
    """

    cursor.execute(sql_props, (betank_id,))
    prop_data = cursor.fetchall()
    prop_ids = [row[0] for row in prop_data]
    prop_human_ids = [row[1] for row in prop_data]

    # Motion IDs linked to the betank
    sql_motions = """
      SELECT DISTINCT bm.motion_id, m.motion_human_id
      FROM betank_motion bm
      JOIN motion m ON bm.motion_id = m.motion_id
      WHERE bm.betank_id = %s
      ORDER BY bm.motion_id
    """
    cursor.execute(sql_motions, (betank_id,))
    motion_data = cursor.fetchall()

    motion_ids = [row[0] for row in motion_data]
    motion_human_ids = [row[1] for row in motion_data]

    # Proposal titles for the betank, ordered by punkt
    sql_proposal_titles = """
        SELECT p.title
        FROM proposal p
        WHERE p.betankande_id = %s
        ORDER BY p.punkt ASC
    """
    cursor.execute(sql_proposal_titles, (betank_id,))
    forslag_titles = [row[0] for row in cursor.fetchall()]

    sql_summaries = """
        SELECT COUNT(*)
        FROM aisummary s
        WHERE s.betankande_id = %s;
    """
    cursor.execute(sql_summaries, (betank_id,))
    count = cursor.fetchone()[0]

    return {
        "prop_ids": prop_ids,
        "motion_ids": motion_ids,
        "forslag_titles": forslag_titles,
        "motioner_human_ids": motion_human_ids,
        "propositioner_human_ids": prop_human_ids,
        "ai_summary_count": count
    }

def insert_summary(conn, summary, betank_id, prompt, model, stats, token_stats):
    cursor = conn.cursor()
    insert_summary = """
        INSERT INTO aisummary
        (betankande_id, summary, prompt, model, stats, token_stats, created_at, updated_at)
        VALUES (%s, %s, %s, %s, %s, %s, NOW(6), NOW(6));
    """
    values = (betank_id, summary, prompt, model, stats, token_stats)
    cursor.execute(insert_summary, values)
    conn.commit()


def insert_betank(conn, betank : dict):
  cursor = conn.cursor()
  try:
    betank_date = datetime.strptime(betank['date'], "%Y-%m-%d").date()
  except Exception:
    logging.warning("Could not parse date %r, skipping insert", betank['date'])
    return
  insert_betank = """
    INSERT INTO betankande
        (id, date, title, upcoming, forslag_length, human_id, created_at, updated_at)
    VALUES (%s, %s, %s, %s, %s, %s, NOW(), NOW())
    ON DUPLICATE KEY UPDATE
        id=%s, date=%s, title=%s, upcoming=%s, forslag_length=%s, human_id=%s, updated_at= IF(
        date <> VALUES(date)
        OR title <> VALUES(title)
        OR upcoming <> VALUES(upcoming)
        OR forslag_length <> VALUES(forslag_length)
        OR human_id <> VALUES(human_id),
        NOW(),
        updated_at
    );
  """

  values = (betank['id'], betank_date, betank['title'], int(betank['upcoming']), len(betank['forslag']), betank["human_id"]) * 2
  cursor.execute(insert_betank, values)
  conn.commit()
  # Only insert links - motions/propositions are fetched separately by get_motioner/get_propositioner
  for motion_id in betank['motioner']:
    insert_link = "INSERT IGNORE INTO betank_motion (betank_id, motion_id) VALUES (%s, %s)"
    cursor.execute(insert_link, (betank['id'], motion_id))
    conn.commit()

  for prop_id in betank['propositioner']:
    insert_link = "INSERT IGNORE INTO betank_prop (betank_id, prop_id) VALUES (%s, %s)"
    cursor.execute(insert_link, (betank['id'], prop_id))
    conn.commit()

  counter = 0
  for forslag in betank['forslag']:
    proposal_id = f"{betank['id']}:{counter}"
    insert_proposal = """
        INSERT INTO proposal
            (id, betankande_id, title, punkt, votes_for, votes_against, votes_abstain, votes_absent)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
        ON DUPLICATE KEY UPDATE
            betankande_id=%s, title=%s, punkt=%s, votes_for=%s, votes_against=%s, votes_abstain=%s, votes_absent=%s;
    """
    values = (
        proposal_id, betank['id'], html.unescape(forslag[0]), counter, forslag[1], forslag[2], forslag[3], forslag[4],
        betank['id'], html.unescape(forslag[0]), counter, forslag[1], forslag[2], forslag[3], forslag[4],
    )
    cursor.execute(insert_proposal, values)
    conn.commit()

    counter += 1


def count_motions(conn):
    cursor = conn.cursor()
    cursor.execute("SELECT COUNT(*) FROM motion")
    return cursor.fetchone()[0]


def parse_author(author_str):
    """
    Parse author string like 'av Tobias Andersson (SD)' into (name, party).
    Returns (name, party) tuple. If format doesn't match, returns (author_str, None).

    Handles edge cases:
    - "m.fl." suffix is stripped from names
    - Party codes like "båda SD" normalized to "SD", "M, KD" preserved as "M, KD"
    """
    import re
    if not author_str:
        return (None, None)

    # Known party abbreviations (ordered longest first to match SD before S)
    PARTIES = ['SD', 'KD', 'MP', 'S', 'M', 'C', 'V', 'L']

    # Match pattern: "av Name Name (PARTY)"
    match = re.match(r'^av\s+(.+?)\s*\(([^)]+)\)\s*$', author_str)
    if match:
        name = match.group(1).strip()
        party_raw = match.group(2).strip()

        # Strip "m.fl." from name (meaning "and others")
        name = re.sub(r'\s+m\.?\s*fl\.?\s*$', '', name, flags=re.IGNORECASE).strip()

        # Extract all party codes found in the string
        # Handles cases like "båda SD", "M, KD", "alla S" etc.
        found_parties = []
        for p in PARTIES:
            if re.search(r'\b' + p + r'\b', party_raw):
                found_parties.append(p)

        if found_parties:
            party = ', '.join(found_parties)
        else:
            party = party_raw

        return (name, party)

    # Fallback: put everything in name
    return (author_str, None)


def insert_motion(conn, motion):
    if motion.get("title") == "Motionen utgår":
        return
    cursor = conn.cursor()
    author = motion.get("author")
    author_name, author_party = parse_author(author)
    sql = (
        "INSERT INTO motion "
        "(motion_id, title, motion_human_id, author, author_name, author_party, publicerad, organ, num_yrkanden) "
        "VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s) "
        "ON DUPLICATE KEY UPDATE "
        "motion_id=%s, title=%s, motion_human_id=%s, author=%s, author_name=%s, author_party=%s, publicerad=%s, organ=%s, num_yrkanden=%s;"
    )
    values = (
        motion["motionId"],
        motion["title"],
        motion["motionHumanId"],
        author,
        author_name,
        author_party,
        motion.get("publicerad"),
        motion.get("organ"),
        motion.get("numYrkanden"),
    ) * 2
    cursor.execute(sql, values)
    conn.commit()


def count_propositions(conn):
    cursor = conn.cursor()
    cursor.execute("SELECT COUNT(*) FROM proposition")
    return cursor.fetchone()[0]


def insert_proposition(conn, prop):
    cursor = conn.cursor()
    sql = (
        "INSERT INTO proposition "
        "(prop_id, title, prop_human_id, publicerad, organ, num_yrkanden) "
        "VALUES (%s, %s, %s, %s, %s, %s) "
        "ON DUPLICATE KEY UPDATE "
        "prop_id=%s, title=%s, prop_human_id=%s, publicerad=%s, organ=%s, num_yrkanden=%s;"
    )
    values = (
        prop["propId"],
        prop["title"],
        prop["propHumanId"],
        prop.get("publicerad"),
        prop.get("organ"),
        prop.get("numYrkanden"),
    ) * 2
    cursor.execute(sql, values)
    conn.commit()


def insert_ledamot_dont_overwrite(conn, ledamot):
    cursor = conn.cursor()
    valkrets = ledamot.get("valkrets")
    extra = json.dumps({"valkrets": valkrets}) if valkrets else None
    sql = (
        "INSERT IGNORE INTO parliament_member "
        "(id, name, party, gender, birth_year, profile_pic_url, extra) "
        "VALUES (%s, %s, %s, %s, %s, %s, %s);"
    )
    values = (
        ledamot["intressentId"],
        ledamot["name"],
        ledamot["parti"],
        ledamot["kon"],
        ledamot["fodd"],
        ledamot["profilePicUrl"],
        extra,
    )
    cursor.execute(sql, values)
    conn.commit()

def insert_ledamot(conn, ledamot):
    cursor = conn.cursor()
    valkrets = ledamot.get("valkrets")
    extra = json.dumps({"valkrets": valkrets}) if valkrets else None
    sql = (
        "INSERT INTO parliament_member "
        "(id, name, party, gender, birth_year, profile_pic_url, extra) "
        "VALUES (%s, %s, %s, %s, %s, %s, %s) "
        "ON DUPLICATE KEY UPDATE "
        "name=%s, party=%s, gender=%s, birth_year=%s, profile_pic_url=%s, extra=%s;"
    )
    values = (
        ledamot["intressentId"],
        ledamot["name"],
        ledamot["parti"],
        ledamot["kon"],
        ledamot["fodd"],
        ledamot["profilePicUrl"],
        extra,
        # ON DUPLICATE KEY UPDATE (id is the key, not repeated)
        ledamot["name"],
        ledamot["parti"],
        ledamot["kon"],
        ledamot["fodd"],
        ledamot["profilePicUrl"],
        extra,
    )
    cursor.execute(sql, values)
    conn.commit()

def insert_vote_info(conn, betank_id, detailed_vote_info: Dict):
  def to_int(v):
    try:
      return int(v) if v not in (None, "") else None
    except:
      return None

  cursor = conn.cursor()
  vote       = detailed_vote_info.get("vote")
  punkt      = to_int(detailed_vote_info.get("punkt"))
  intressent = detailed_vote_info.get("intressentId")
  proposal_id = f"{betank_id}:{punkt}"

  sql = (
    "INSERT INTO parliament_member_vote "
    "(proposal_id, member_id, vote_type) "
    "VALUES (%s, %s, %s) "
    "ON DUPLICATE KEY UPDATE "
    "vote_type=%s;"
  )
  values = (proposal_id, intressent, vote, vote)
  cursor.execute(sql, values)
  conn.commit()


def find_upcoming_betanks_without_summary(conn):
    """
    Return all rows from betankande where upcoming=1 and there is no
    corresponding aisummary. Results are returned as a list
    of dicts with keys: id, date, title, upcoming, forslag_length, votes.
    """
    cursor = conn.cursor()
    query = """
        SELECT b.id, b.date, b.title, b.upcoming, b.forslag_length, b.votes, b.human_id
        FROM betankande AS b
        WHERE b.upcoming = 1
          AND NOT EXISTS (
              SELECT 1
              FROM aisummary AS a
              WHERE a.betankande_id = b.id
          )
        ORDER BY b.date ASC, b.id ASC
    """
    cursor.execute(query)
    rows = cursor.fetchall()
    cols = [c[0] for c in cursor.description]
    return [dict(zip(cols, r)) for r in rows]

def finished_betank_exists(conn, betank_id: str) -> bool:
    """Check if a finished betänkande already exists in the database."""
    cursor = conn.cursor()
    cursor.execute("SELECT 1 FROM betankande WHERE id = %s AND upcoming = 0 LIMIT 1", (betank_id,))
    return cursor.fetchone() is not None


def delete_uservoted_from_finished_betanks(conn):
  cursor = conn.cursor()
  delete_uservoted = """
      DELETE uv
    FROM user_voted uv
    JOIN betankande b
      ON SUBSTRING_INDEX(uv.proposal_id, ':', 1) = b.id
    WHERE b.upcoming = 0;
  """
  cursor.execute(delete_uservoted)
  deleted_entries = cursor.rowcount
  conn.commit()

  return deleted_entries


def insert_dok_forslag(conn, betank_id, forslag_number, dok_forslag):
    """
    Insert a dok_forslag entry linking a forslag to a motion/proposition.

    dok_forslag should contain:
        - dok_human_id: e.g. "2025/26:2792"
        - dok_type: "motion" or "proposition"
        - yrkande: e.g. "1", "1 och 6", or None
        - passed: True, False, or None
    """
    cursor = conn.cursor()

    # Look up the actual dok_id from motion/proposition tables
    dok_id = None
    dok_human_id = dok_forslag.get('dok_human_id')
    dok_type = dok_forslag.get('dok_type')

    if dok_type == 'motion':
        cursor.execute(
            "SELECT motion_id FROM motion WHERE motion_human_id = %s LIMIT 1",
            (dok_human_id,)
        )
        result = cursor.fetchone()
        if result:
            dok_id = result[0]
    elif dok_type == 'proposition':
        cursor.execute(
            "SELECT prop_id FROM proposition WHERE prop_human_id = %s LIMIT 1",
            (dok_human_id,)
        )
        result = cursor.fetchone()
        if result:
            dok_id = result[0]

    sql = """
        INSERT INTO dok_forslag
        (betank_id, forslag_number, dok_id, dok_type, dok_human_id, yrkande, passed)
        VALUES (%s, %s, %s, %s, %s, %s, %s)
        ON DUPLICATE KEY UPDATE
        dok_id = VALUES(dok_id),
        dok_type = VALUES(dok_type),
        yrkande = VALUES(yrkande),
        passed = VALUES(passed);
    """

    passed = dok_forslag.get('passed')
    # Convert Python bool/None to MySQL compatible values
    if passed is True:
        passed_val = 1
    elif passed is False:
        passed_val = 0
    else:
        passed_val = None

    values = (
        betank_id,
        forslag_number,
        dok_id,
        dok_type,
        dok_human_id,
        dok_forslag.get('yrkande'),
        passed_val
    )
    cursor.execute(sql, values)
    conn.commit()


def insert_dok_forslag_batch(conn, betank_id, forslag_number, dok_forslag_list):
    """
    Insert multiple dok_forslag entries for a single forslag.
    """
    for dok_forslag in dok_forslag_list:
        insert_dok_forslag(conn, betank_id, forslag_number, dok_forslag)




if __name__ == "__main__":#
  #For testing
  config = dotenv_values("../.env")
  config = {
    'user': config.get("DB_USER"),
    'password': config.get("DB_PASSWORD"),
    'host': config.get("DB_HOST"),
    'database': config.get("DB_NAME")
  }

  whatever = connect(config)
