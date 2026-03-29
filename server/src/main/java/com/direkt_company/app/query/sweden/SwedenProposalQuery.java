package com.direkt_company.app.query.sweden;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import javax.sql.DataSource;

import org.json.JSONArray;
import org.json.JSONObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.direkt_company.app.Util;
import com.direkt_company.app.model.base.AISummary;
import com.direkt_company.app.model.base.Betankande;
import com.zaxxer.hikari.HikariDataSource;

import io.ebean.DB;

/**
 * Sweden-specific database queries (Riksdagen).
 * For shared base-table queries, see {@link com.direkt_company.app.query.BetankandeQuery}
 * and {@link com.direkt_company.app.DbHandler}.
 */
public class SwedenProposalQuery {
    private static final Logger log = LoggerFactory.getLogger(SwedenProposalQuery.class);

    private final HikariDataSource dataSource;

    public SwedenProposalQuery(DataSource dataSource) {
        this.dataSource = (HikariDataSource) dataSource;
    }

    public HikariDataSource getDataSource() {
        return dataSource;
    }

    public JSONObject getLedamotVotes(String betankId, int punkt) {
        JSONObject returnMap = new JSONObject();
        String proposalId = betankId + ":" + punkt;

        try (Connection conn = dataSource.getConnection()) {
            String sql = """
                SELECT pmv.vote_type, pmv.member_id,
                       pm.name, pm.party, pm.profile_pic_url, pm.gender, pm.birth_year,
                       JSON_UNQUOTE(JSON_EXTRACT(pm.extra, '$.valkrets')) AS valkrets
                FROM parliament_member_vote pmv
                LEFT JOIN parliament_member pm ON pm.id = pmv.member_id
                WHERE pmv.proposal_id = ?
                ORDER BY pmv.id ASC
            """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, proposalId);

                try (ResultSet res = ps.executeQuery()) {
                    JSONArray ledamotVoteArray = new JSONArray();
                    while (res.next()) {
                        JSONObject j = new JSONObject();
                        j.put("vote", res.getString("vote_type"));
                        j.put("punkt", punkt);
                        j.put("intressentId", res.getString("member_id"));
                        j.put("name", res.getString("name"));
                        j.put("profilePicUrl", res.getString("profile_pic_url"));
                        j.put("kon", res.getString("gender"));
                        j.put("parti", res.getString("party"));

                        int birthYear = res.getInt("birth_year");
                        j.put("fodd", res.wasNull() ? JSONObject.NULL : birthYear);

                        String valkrets = res.getString("valkrets");
                        j.put("valkrets", res.wasNull() ? JSONObject.NULL : valkrets);

                        ledamotVoteArray.put(j);
                    }
                    returnMap.put("ledamot_votes", ledamotVoteArray);
                }
            }
        } catch (SQLException ex) {
            log.error("Failed to query ledamot votes for proposal {}", proposalId, ex);
            return null;
        }

        return returnMap;
    }

    public JSONObject getForslagVotes(String betankId) {
        JSONObject returnMap = new JSONObject();
        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT votes_for, votes_against, votes_abstain, votes_absent FROM proposal WHERE betankande_id=? ORDER BY punkt ASC;");
            ps.setString(1, betankId);
            ResultSet res = ps.executeQuery();
            JSONArray forslagVotes = new JSONArray();
            while (res.next()) {
                forslagVotes.put(new JSONArray(Arrays.asList(
                    res.getString("votes_for"), res.getString("votes_against"),
                    res.getString("votes_abstain"), res.getString("votes_absent"))));
            }
            returnMap.put("forslag_votes", forslagVotes);
        } catch (SQLException ex) {
            log.error("Failed to query proposal votes for betankId {}", betankId, ex);
            return null;
        }

        return returnMap;
    }

    public JSONObject getBetankande(String betankId, boolean quick) {
        JSONObject returnMap = new JSONObject();

        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement selectBetank = conn.prepareStatement("SELECT * FROM betankande WHERE id = ?");
            selectBetank.setString(1, betankId);
            ResultSet res = selectBetank.executeQuery();
            if (res.next()) {
                returnMap.put("id", res.getString("id"));
                returnMap.put("title", res.getString("title"));
                returnMap.put("upcoming", res.getInt("upcoming") == 1);
                returnMap.put("date", res.getDate("date").toString());
                returnMap.put("human_id", res.getString("human_id"));
                returnMap.put("created_at", res.getString("created_at"));
                returnMap.put("updated_at", res.getString("updated_at"));
            } else {
                log.warn("Betankande not found: {}", betankId);
            }
            if (quick) {
                return returnMap;
            }
        } catch (SQLException ex) {
            log.error("Failed to query betankande {}", betankId, ex);
            return null;
        }

        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement selectMotioner = conn.prepareStatement("""
                SELECT m.motion_id, m.title\r
                FROM motion m\r
                JOIN betank_motion bm \r
                  ON m.motion_id = bm.motion_id\r
                WHERE bm.betank_id = ?;""");
            selectMotioner.setString(1, betankId);
            ResultSet res = selectMotioner.executeQuery();
            JSONArray motionerIds = new JSONArray();
            JSONArray motionerTitles = new JSONArray();

            while (res.next()) {
                motionerIds.put(res.getString("motion_id"));
                motionerTitles.put(res.getString("title"));
            }
            returnMap.put("motioner", motionerIds);
            returnMap.put("motioner_titles", motionerTitles);
        } catch (SQLException ex) {
            log.error("Failed to query motioner for betankId {}", betankId, ex);
            return null;
        }

        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement selectPropositioner = conn.prepareStatement("""
                SELECT p.prop_id, p.title\r
                FROM proposition p\r
                JOIN betank_prop bp \r
                  ON p.prop_id  = bp.prop_id\r
                WHERE bp.betank_id = ?;""");
            selectPropositioner.setString(1, betankId);
            ResultSet res = selectPropositioner.executeQuery();
            JSONArray propIds = new JSONArray();
            JSONArray propTitles = new JSONArray();

            while (res.next()) {
                propIds.put(res.getString("prop_id"));
                propTitles.put(res.getString("title"));
            }
            returnMap.put("propositioner", propIds);
            returnMap.put("propositioner_titles", propTitles);
        } catch (SQLException ex) {
            log.error("Failed to query propositioner for betankId {}", betankId, ex);
            return null;
        }

        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement selectForslag = conn.prepareStatement(
                "SELECT title FROM proposal WHERE betankande_id=? ORDER BY punkt ASC;");
            selectForslag.setString(1, betankId);
            ResultSet res = selectForslag.executeQuery();
            JSONArray forslagTexts = new JSONArray();

            while (res.next()) {
                forslagTexts.put(res.getString("title"));
            }
            returnMap.put("forslag_titles", forslagTexts);
        } catch (SQLException ex) {
            log.error("Failed to query forslag for betankId {}", betankId, ex);
            return null;
        }

        try (Connection conn = dataSource.getConnection()) {
            PreparedStatement selectSummary = conn.prepareStatement(
                "SELECT summary, model, prompt, stats, token_stats, created_at, updated_at FROM aisummary WHERE betankande_id=?;");
            selectSummary.setString(1, betankId);

            ResultSet res = selectSummary.executeQuery();
            JSONObject jsonObject = new JSONObject();
            while (res.next()) {
                jsonObject.put("summary", res.getString("summary"));
                jsonObject.put("ai_model", res.getString("model"));
                jsonObject.put("prompt", res.getString("prompt"));
                jsonObject.put("stats", res.getString("stats"));
                jsonObject.put("token_stats", res.getString("token_stats"));
                jsonObject.put("created_at", res.getString("created_at"));
                jsonObject.put("updated_at", res.getString("updated_at"));
            }
            returnMap.put("ai_summary", jsonObject);
        } catch (SQLException ex) {
            log.error("Failed to query AI summary for betankId {}", betankId, ex);
            return null;
        }

        return returnMap;
    }

    public JSONArray getSortedBetanks(String sortOption, boolean upcoming, int offset, String searchTerm) {
        boolean sortByInterest = "interest".equals(sortOption);
        int pageSize = 15;

        var query = DB.find(Betankande.class)
                .where()
                .eq("upcoming", upcoming)
                .icontains("title", searchTerm);

        List<Betankande> betankanden;
        if (sortByInterest) {
            betankanden = query.findList();
        } else {
            if ("date".equals(sortOption)) {
                query.orderBy(upcoming ? "date asc, id asc" : "date desc, id asc");
            } else if ("votes".equals(sortOption)) {
                query.orderBy("votes desc, id asc");
            } else {
                log.warn("Invalid sorting option: {}", sortOption);
                return new JSONArray();
            }
            betankanden = query.setFirstRow(offset * pageSize).setMaxRows(pageSize).findList();
        }

        List<String> betankIds = betankanden.stream().map(Betankande::getId).toList();
        var summaryMap = DB.find(AISummary.class)
                .where()
                .in("betankandeId", betankIds)
                .findList()
                .stream()
                .collect(java.util.stream.Collectors.toMap(AISummary::getBetankandeId, AISummary::getSummary, (a, b) -> a));

        List<JSONObject> results = betankanden.stream().map(b -> {
            JSONObject obj = new JSONObject();
            obj.put("id", b.getId());
            obj.put("title", b.getTitle());
            obj.put("date", b.getDate().toString());
            obj.put("length", b.getForslagLength());
            obj.put("votes", b.getVotes());

            String summary = summaryMap.get(b.getId());
            String interestScore = Util.extractInterestScore(summary);
            obj.put("interestScore", interestScore != null ? interestScore : JSONObject.NULL);
            return obj;
        }).collect(java.util.stream.Collectors.toList());

        if (sortByInterest) {
            results.sort((a, b) -> {
                int scoreA = parseInterestScore(a.opt("interestScore"));
                int scoreB = parseInterestScore(b.opt("interestScore"));
                return Integer.compare(scoreB, scoreA);
            });

            int start = offset * pageSize;
            int end = Math.min(start + pageSize, results.size());
            results = (start < results.size()) ? results.subList(start, end) : List.of();
        }

        return new JSONArray(results);
    }

    private int parseInterestScore(Object score) {
        if (score == null || score == JSONObject.NULL) return 0;
        try {
            return Integer.parseInt(score.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
