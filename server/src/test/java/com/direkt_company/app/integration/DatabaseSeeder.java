package com.direkt_company.app.integration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Inserts and removes a small set of synthetic test rows.
 * All IDs are prefixed with "_test" so they are easy to identify and clean up.
 * Uses plain JDBC — no Ebean dependency — so it works before Ebean is initialized.
 *
 * Tables seeded (modern shared schema used by both Sweden and EU):
 *   betankande, parliament_member, parliament_member_vote, user_votes
 */
public final class DatabaseSeeder {

    /** Betankande id — fits in varchar(15) used by Sweden schema. */
    public static final String BETANK_ID  = "_testbet001";
    /** proposal_id / vote_id format used by parliament_member_vote, user_votes, user_voted. */
    public static final String VOTE_ID    = "_testbet001:0";
    /** parliament_member id. */
    public static final String MEMBER_ID  = "_testmem001";

    private DatabaseSeeder() {}

    /** Insert all test rows. Safe to call multiple times (uses INSERT IGNORE). */
    public static void seed(Connection conn) throws SQLException {
        exec(conn,
            "INSERT IGNORE INTO betankande (id, title, date, upcoming, highlighted, votes, forslag_length, human_id, created_at, updated_at) " +
            "VALUES (?, 'Test Betänkande', '2026-01-01', 0, 1, 0, 1, 'TESTHID1', NOW(), NOW())",
            BETANK_ID);

        exec(conn,
            "INSERT IGNORE INTO parliament_member (id, name, party, gender, birth_year, profile_pic_url) " +
            "VALUES (?, 'Test Member', 'S', 'K', 1980, 'https://example.com/test.jpg')",
            MEMBER_ID);

        exec(conn,
            "INSERT IGNORE INTO parliament_member_vote (proposal_id, member_id, vote_type) " +
            "VALUES (?, ?, 'YES')",
            VOTE_ID, MEMBER_ID);

        exec(conn,
            "INSERT IGNORE INTO user_votes (proposal_id, votes_for, votes_against) " +
            "VALUES (?, 10, 5)",
            VOTE_ID);
    }

    /** Remove all test rows in dependency-safe order. */
    public static void cleanup(Connection conn) throws SQLException {
        exec(conn, "DELETE FROM parliament_member_vote WHERE proposal_id = ?",  VOTE_ID);
        exec(conn, "DELETE FROM user_voted           WHERE proposal_id = ?",    VOTE_ID);
        exec(conn, "DELETE FROM user_votes           WHERE proposal_id = ?",    VOTE_ID);
        exec(conn, "DELETE FROM parliament_member    WHERE id = ?",             MEMBER_ID);
        exec(conn, "DELETE FROM betankande           WHERE id = ?",             BETANK_ID);
    }

    private static void exec(Connection conn, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }
}
