package com.direkt_company.app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.json.JSONArray;
import org.json.JSONObject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.direkt_company.app.model.sweden.DokForslag;
import com.direkt_company.app.model.sweden.Motion;
import com.direkt_company.app.model.sweden.Proposition;
import com.zaxxer.hikari.HikariDataSource;

import io.ebean.DB;
import io.ebean.SqlRow;

public class Statistics {
    private static final Logger log = LoggerFactory.getLogger(Statistics.class);

    HikariDataSource dataSource;

    public Statistics(DataSource dataSource) {
        this.dataSource = (HikariDataSource) dataSource;
    }

    /**
     * Find betänkanden that reference a specific motion.
     * Uses betank_motion relationship table.
     */
    public JSONArray getBetankandenForMotion(String motionId) {
        JSONArray results = new JSONArray();
        try (Connection conn = dataSource.getConnection()) {
            String sql = """
                SELECT b.id, b.title, b.date, b.human_id, b.upcoming
                FROM betankande b
                JOIN betank_motion bm ON b.id = bm.betank_id
                WHERE bm.motion_id = ?
                ORDER BY b.date DESC
            """;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, motionId);

                try (ResultSet res = ps.executeQuery()) {
                    while (res.next()) {
                        JSONObject obj = new JSONObject();
                        obj.put("id", res.getString("id"));
                        obj.put("title", res.getString("title"));
                        obj.put("date", res.getDate("date") != null ? res.getDate("date").toString() : JSONObject.NULL);
                        obj.put("humanId", res.getString("human_id"));
                        obj.put("upcoming", res.getBoolean("upcoming"));
                        results.put(obj);
                    }
                }
            }
        } catch (SQLException ex) {
            log.error("Failed to query betankanden for motion {}", motionId, ex);
        }
        return results;
    }

    /**
     * Get filtered motioner with optional author, party, date, and passed filters.
     * Returns JSONObject with "data" (array) and "totalCount" (int).
     */
    public JSONObject getFilteredMotioner(int offset, int pageSize, String searchTerm, String authorFilter, String partyFilter, LocalDate dateFrom, LocalDate dateTo, String passedFilter) {
        JSONArray results = new JSONArray();

        var query = DB.find(Motion.class).where();

        if (searchTerm != null && !searchTerm.isEmpty()) {
            query.or()
                .icontains("title", searchTerm)
                .icontains("motionHumanId", searchTerm)
                .icontains("authorName", searchTerm)
                .endOr();
        }
        if (authorFilter != null && !authorFilter.isEmpty()) {
            query.eq("authorName", authorFilter);
        }
        if (partyFilter != null && !partyFilter.isEmpty()) {
            query.contains("authorParty", partyFilter);
        }
        if (dateFrom != null) {
            query.ge("publicerad", dateFrom);
        }
        if (dateTo != null) {
            query.le("publicerad", dateTo);
        }
        if ("passed".equals(passedFilter)) {
            List<String> ids = DB.find(DokForslag.class).select("dokId")
                .where().eq("dokType", "motion").eq("passed", true).isNotNull("dokId")
                .findSingleAttributeList();
            query.in("motionId", ids);
        } else if ("not_passed".equals(passedFilter)) {
            List<String> ids = DB.find(DokForslag.class).select("dokId")
                .where().eq("dokType", "motion").eq("passed", false).isNotNull("dokId")
                .findSingleAttributeList();
            query.in("motionId", ids);
        }

        int totalCount = query.findCount();

        List<Motion> motioner = query
                .orderBy("publicerad desc")
                .setFirstRow(offset * pageSize)
                .setMaxRows(pageSize)
                .findList();

        List<String> motionIds = new ArrayList<>();
        for (Motion m : motioner) {
            motionIds.add(m.getMotionId());
        }
        Map<String, boolean[]> passedStatus = getPassedStatusForDocs(motionIds, "motion");

        for (Motion m : motioner) {
            JSONObject obj = new JSONObject();
            obj.put("id", m.getMotionId());
            obj.put("title", m.getTitle());
            obj.put("humanId", m.getMotionHumanId());
            obj.put("author", m.getAuthor());
            obj.put("authorName", m.getAuthorName());
            obj.put("authorParty", m.getAuthorParty());
            obj.put("publicerad", m.getPublicerad() != null ? m.getPublicerad().toString() : JSONObject.NULL);
            obj.put("organ", m.getOrgan());
            obj.put("numYrkanden", m.getNumYrkanden() != null ? m.getNumYrkanden() : JSONObject.NULL);
            boolean[] status = passedStatus.get(m.getMotionId());
            obj.put("hasPassed", status != null && status[0]);
            obj.put("hasNotPassed", status != null && status[1]);
            results.put(obj);
        }

        JSONObject response = new JSONObject();
        response.put("data", results);
        response.put("totalCount", totalCount);
        return response;
    }

    /**
     * Get filtered propositioner with optional date and passed filters.
     * Returns JSONObject with "data" (array) and "totalCount" (int).
     */
    public JSONObject getFilteredPropositioner(int offset, int pageSize, String searchTerm, LocalDate dateFrom, LocalDate dateTo, String passedFilter) {
        JSONArray results = new JSONArray();

        var query = DB.find(Proposition.class).where();

        if (searchTerm != null && !searchTerm.isEmpty()) {
            query.or()
                .icontains("title", searchTerm)
                .icontains("propHumanId", searchTerm)
                .endOr();
        }
        if (dateFrom != null) {
            query.ge("publicerad", dateFrom);
        }
        if (dateTo != null) {
            query.le("publicerad", dateTo);
        }
        if ("passed".equals(passedFilter)) {
            List<String> ids = DB.find(DokForslag.class).select("dokId")
                .where().eq("dokType", "proposition").eq("passed", true).isNotNull("dokId")
                .findSingleAttributeList();
            query.in("propId", ids);
        } else if ("not_passed".equals(passedFilter)) {
            List<String> ids = DB.find(DokForslag.class).select("dokId")
                .where().eq("dokType", "proposition").eq("passed", false).isNotNull("dokId")
                .findSingleAttributeList();
            query.in("propId", ids);
        }

        int totalCount = query.findCount();

        List<Proposition> propositioner = query
                .orderBy("publicerad desc")
                .setFirstRow(offset * pageSize)
                .setMaxRows(pageSize)
                .findList();

        List<String> propIds = new ArrayList<>();
        for (Proposition p : propositioner) {
            propIds.add(p.getPropId());
        }
        Map<String, boolean[]> passedStatus = getPassedStatusForDocs(propIds, "proposition");

        for (Proposition p : propositioner) {
            JSONObject obj = new JSONObject();
            obj.put("id", p.getPropId());
            obj.put("title", p.getTitle());
            obj.put("humanId", p.getPropHumanId());
            obj.put("publicerad", p.getPublicerad() != null ? p.getPublicerad().toString() : JSONObject.NULL);
            obj.put("organ", p.getOrgan());
            obj.put("numYrkanden", p.getNumYrkanden() != null ? p.getNumYrkanden() : JSONObject.NULL);
            boolean[] status = passedStatus.get(p.getPropId());
            obj.put("hasPassed", status != null && status[0]);
            obj.put("hasNotPassed", status != null && status[1]);
            results.put(obj);
        }

        JSONObject response = new JSONObject();
        response.put("data", results);
        response.put("totalCount", totalCount);
        return response;
    }

    /**
     * Get passed/not-passed status for a list of document IDs.
     * Returns map of dokId -> boolean[]{hasPassed, hasNotPassed}.
     */
    public Map<String, boolean[]> getPassedStatusForDocs(List<String> dokIds, String dokType) {
        Map<String, boolean[]> result = new HashMap<>();
        if (dokIds.isEmpty()) return result;

        List<DokForslag> forslagList = DB.find(DokForslag.class)
                .where()
                .eq("dokType", dokType)
                .in("dokId", dokIds)
                .isNotNull("passed")
                .findList();

        for (DokForslag f : forslagList) {
            boolean[] status = result.computeIfAbsent(f.getDokId(), k -> new boolean[]{false, false});
            if (Boolean.TRUE.equals(f.getPassed())) {
                status[0] = true;
            } else if (Boolean.FALSE.equals(f.getPassed())) {
                status[1] = true;
            }
        }

        return result;
    }

    /**
     * Get Swedish political parties (hardcoded).
     */
    public JSONArray getParties() {
        JSONArray parties = new JSONArray();
        String[][] partyData = {
            {"S", "Socialdemokraterna"},
            {"M", "Moderaterna"},
            {"SD", "Sverigedemokraterna"},
            {"C", "Centerpartiet"},
            {"V", "Vänsterpartiet"},
            {"KD", "Kristdemokraterna"},
            {"L", "Liberalerna"},
            {"MP", "Miljöpartiet"}
        };
        for (String[] p : partyData) {
            JSONObject obj = new JSONObject();
            obj.put("abbreviation", p[0]);
            obj.put("name", p[1]);
            parties.put(obj);
        }
        return parties;
    }

    /**
     * Get motion authors with their profile pics (paginated).
     * Uses indexed author_name column with exact match to parliament_member.name.
     */
    public JSONArray getMotionAuthors(int offset, int limit) {
        JSONArray results = new JSONArray();

        String sql = """
            SELECT
                m.author_name AS name,
                l.profile_pic_url,
                COALESCE(l.party, m.author_party) AS parti,
                COUNT(*) AS motion_count
            FROM motion m
            LEFT JOIN parliament_member l ON m.author_name = l.name
            WHERE m.author_name IS NOT NULL
            GROUP BY m.author_name, l.profile_pic_url, COALESCE(l.party, m.author_party)
            ORDER BY motion_count DESC
            LIMIT :limit OFFSET :offset
        """;

        List<SqlRow> rows = DB.sqlQuery(sql)
                .setParameter("limit", limit)
                .setParameter("offset", offset)
                .findList();

        for (SqlRow row : rows) {
            JSONObject obj = new JSONObject();
            obj.put("name", row.getString("name"));
            obj.put("motionCount", row.getInteger("motion_count"));
            obj.put("profilePicUrl", row.getString("profile_pic_url") != null ? row.getString("profile_pic_url") : JSONObject.NULL);
            obj.put("parti", row.getString("parti") != null ? row.getString("parti") : JSONObject.NULL);
            results.put(obj);
        }

        return results;
    }

    /**
     * Get motion count per party.
     * Uses indexed author_party column for fast counting.
     */
    public JSONArray getMotionCountByParty() {
        JSONArray results = new JSONArray();
        String[] parties = {"S", "M", "SD", "C", "V", "KD", "L", "MP"};

        for (String party : parties) {
            int count = DB.find(Motion.class)
                    .where()
                    .contains("authorParty", party)
                    .findCount();

            JSONObject obj = new JSONObject();
            obj.put("party", party);
            obj.put("count", count);
            results.put(obj);
        }

        return results;
    }
}
