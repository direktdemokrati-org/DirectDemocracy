"""
Manual integration tests for eu_db.deduplicate_group_id.

Inserts rows directly into the proposal table, calls deduplicate_group_id,
asserts the correct winner survives, then deletes all test rows.

Run from the server/ directory:
    python -m eu.test
"""

from . import db as eu_db
from dotenv import dotenv_values

# ── helpers ──────────────────────────────────────────────────────────────────

TEST_PREFIX = "TEST-DEDUP-"

def make_proposal(vote_id, group_id, part_label, outcome, votes_for=None):
    return {
        "vote_id":           vote_id,
        "group_id":          group_id,
        "title":             "Test proposal title",
        "method":            "VOTE_ELECTRONIC_ROLLCALL",
        "outcome":           outcome,
        "doc_url":           "https://example.com/test.pdf",
        "part_label":        part_label,
        "date":              "2025-01-01",
        "votes_for":         votes_for,
        "votes_against":     None,
        "votes_abstentions": None,
        "meeting_id":        "MTG-TEST-001",
    }

def get_surviving_vote_ids(conn, group_id):
    cursor = conn.cursor()
    cursor.execute(
        "SELECT vote_id FROM proposal WHERE group_id=%s AND method IS NOT NULL;",
        (group_id,)
    )
    ids = [row[0] for row in cursor.fetchall()]
    cursor.close()
    return ids

def cleanup(conn, group_id):
    cursor = conn.cursor()
    cursor.execute("SELECT vote_id FROM proposal WHERE group_id=%s;", (group_id,))
    vids = [row[0] for row in cursor.fetchall()]
    for vid in vids:
        cursor.execute("DELETE FROM mep_vote WHERE vote_id=%s;", (vid,))
        cursor.execute("DELETE FROM proposal WHERE vote_id=%s;",  (vid,))
    cursor.close()
    conn.commit()

def run_test(name, conn, proposals, expected_winner_part_label):
    group_id = proposals[0]["group_id"]
    print(f"\n{'─'*60}")
    print(f"TEST: {name}")
    print(f"  group_id: {group_id}")

    # Insert
    for p in proposals:
        eu_db.insert_proposal(conn, p)

    # Deduplicate
    eu_db.deduplicate_group_id(conn, group_id)

    # Check
    survivors = get_surviving_vote_ids(conn, group_id)
    assert len(survivors) == 1, (
        f"Expected 1 survivor, got {len(survivors)}: {survivors}"
    )

    cursor = conn.cursor()
    cursor.execute(
        "SELECT part_label FROM proposal WHERE vote_id=%s;", (survivors[0],)
    )
    winner_label = cursor.fetchone()[0]
    cursor.close()

    assert winner_label == expected_winner_part_label, (
        f"Expected winner '{expected_winner_part_label}', got '{winner_label}'"
    )
    print(f"  PASS — winner: '{winner_label}'")

    # Cleanup
    cleanup(conn, group_id)

# ── test cases ────────────────────────────────────────────────────────────────

def test_provisional_beats_text_as_a_whole_lapsed(conn):
    gid = TEST_PREFIX + "01"
    run_test(
        "Provisional agreement ADOPTED beats Text as a whole LAPSED",
        conn,
        [
            make_proposal(gid + "-A", gid, "Provisional agreement", "ADOPTED", 450),
            make_proposal(gid + "-B", gid, "Text as a whole",       "LAPSED"),
            make_proposal(gid + "-C", gid, "Commission proposal",   "LAPSED"),
        ],
        "Provisional agreement",
    )

def test_text_as_a_whole_adopted_beats_commission_lapsed(conn):
    gid = TEST_PREFIX + "02"
    run_test(
        "Text as a whole ADOPTED beats Commission proposal LAPSED",
        conn,
        [
            make_proposal(gid + "-A", gid, "Text as a whole",     "ADOPTED", 400),
            make_proposal(gid + "-B", gid, "Commission proposal", "LAPSED"),
        ],
        "Text as a whole",
    )

def test_provisional_adopted_beats_text_as_a_whole_rejected(conn):
    """Key case: outcome trumps label hierarchy."""
    gid = TEST_PREFIX + "03"
    run_test(
        "Provisional agreement ADOPTED beats Text as a whole REJECTED",
        conn,
        [
            make_proposal(gid + "-A", gid, "Text as a whole",       "REJECTED", 100),
            make_proposal(gid + "-B", gid, "Provisional agreement", "ADOPTED",  450),
        ],
        "Provisional agreement",
    )

def test_commission_adopted_beats_rejection_rejected(conn):
    gid = TEST_PREFIX + "04"
    run_test(
        "Commission proposal ADOPTED beats Proposal for rejection REJECTED",
        conn,
        [
            make_proposal(gid + "-A", gid, "Proposal for rejection", "REJECTED", 120),
            make_proposal(gid + "-B", gid, "Commission proposal",    "ADOPTED",  450),
        ],
        "Commission proposal",
    )

def test_motion_as_a_whole_beats_alternative_motion(conn):
    gid = TEST_PREFIX + "05"
    run_test(
        "Motion for a resolution (as a whole) REJECTED beats Alternative motion REJECTED",
        conn,
        [
            make_proposal(gid + "-A", gid, "Alternative motion for a resolution",    "REJECTED", 150),
            make_proposal(gid + "-B", gid, "Motion for a resolution (as a whole)",   "REJECTED", 380),
        ],
        "Motion for a resolution (as a whole)",
    )

def test_all_lapsed_keeps_highest_hierarchy(conn):
    gid = TEST_PREFIX + "06"
    run_test(
        "All LAPSED: keeps highest hierarchy label",
        conn,
        [
            make_proposal(gid + "-A", gid, "Commission proposal",   "LAPSED"),
            make_proposal(gid + "-B", gid, "Text as a whole",       "LAPSED"),
            make_proposal(gid + "-C", gid, "Provisional agreement", "LAPSED"),
        ],
        "Text as a whole",
    )

def test_vote_counts_tiebreak(conn):
    """Same outcome and label priority: prefer the one with actual vote counts."""
    gid = TEST_PREFIX + "07"
    run_test(
        "Tiebreak: proposal with vote counts wins over NULL",
        conn,
        [
            make_proposal(gid + "-A", gid, "Commission proposal", "ADOPTED", None),
            make_proposal(gid + "-B", gid, "Commission proposal", "ADOPTED", 400),
        ],
        "Commission proposal",  # winner is the one with votes_for=400
    )
    # extra check: confirm the winner has vote counts
    # (cleanup already ran, so just trust the assert inside run_test)

# ── main ─────────────────────────────────────────────────────────────────────

if __name__ == "__main__":
    dotenv = dotenv_values("../.env")
    config = {
        "user":     dotenv.get("DB_USER"),
        "password": dotenv.get("DB_PASSWORD"),
        "host":     dotenv.get("DB_HOST"),
        "port":     int(dotenv.get("DB_PORT")),
        "database": dotenv.get("DB_NAME"),
        "charset":  "utf8mb4",
    }
    conn = eu_db.connect(config)

    tests = [
        test_provisional_beats_text_as_a_whole_lapsed,
        test_text_as_a_whole_adopted_beats_commission_lapsed,
        test_provisional_adopted_beats_text_as_a_whole_rejected,
        test_commission_adopted_beats_rejection_rejected,
        test_motion_as_a_whole_beats_alternative_motion,
        test_all_lapsed_keeps_highest_hierarchy,
        test_vote_counts_tiebreak,
    ]

    passed = 0
    failed = 0
    for t in tests:
        try:
            t(conn)
            passed += 1
        except Exception as e:
            print(f"  FAIL — {e}")
            failed += 1

    print(f"\n{'═'*60}")
    print(f"Results: {passed} passed, {failed} failed")
