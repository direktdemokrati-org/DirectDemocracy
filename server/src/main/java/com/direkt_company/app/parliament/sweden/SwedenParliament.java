package com.direkt_company.app.parliament.sweden;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.json.JSONArray;
import org.json.JSONObject;

import com.direkt_company.app.DbHandler;
import com.direkt_company.app.Util;
import com.direkt_company.app.model.base.Betankande;
import com.direkt_company.app.parliament.Parliament;
import com.direkt_company.app.parliament.ParliamentConfig;
import com.direkt_company.app.query.BetankandeQuery;
import com.direkt_company.app.query.sweden.SwedenProposalQuery;

public class SwedenParliament implements Parliament {

    private final DbHandler db;
    private final SwedenProposalQuery swedenQuery;

    private static final ParliamentConfig CONFIG = new ParliamentConfig(
        "sweden",
        "/kommande-beslut",
        "/fardiga-beslut",
        "/votering/:id",
        "/resultat/:id"
    );

    public SwedenParliament(DbHandler db, SwedenProposalQuery swedenQuery) {
        this.db = db;
        this.swedenQuery = swedenQuery;
    }

    // -------------------------------------------------------------------------
    // Listings
    // -------------------------------------------------------------------------

    @Override
    public JSONArray getSortedProposals(String sortOption, boolean upcoming, int offset, String searchTerm) {
        return swedenQuery.getSortedBetanks(sortOption, upcoming, offset, searchTerm);
    }

    // -------------------------------------------------------------------------
    // Home page highlights
    // -------------------------------------------------------------------------

    @Override
    public List<JSONObject> getHighlightedUpcoming() {
        return BetankandeQuery.getHighlightedUpcoming(3).stream()
                .map(this::betankandeToJson)
                .toList();
    }

    @Override
    public List<JSONObject> getHighlightedFinished() {
        return BetankandeQuery.getHighlightedFinished(3).stream()
                .map(this::betankandeToJson)
                .toList();
    }

    private JSONObject betankandeToJson(Betankande b) {
        JSONObject obj = new JSONObject();
        obj.put("id", b.getId());
        obj.put("title", b.getTitle());
        obj.put("upcoming", b.isUpcoming());
        obj.put("date", b.getDate().toString());
        obj.put("human_id", b.getHumanId());
        obj.put("created_at", b.getCreatedAt().toString());
        obj.put("updated_at", b.getUpdatedAt().toString());
        return obj;
    }

    // -------------------------------------------------------------------------
    // Page model building
    // -------------------------------------------------------------------------

    @Override
    public boolean isUpcoming(String proposalId) {
        return BetankandeQuery.isUpcoming(proposalId);
    }

    @Override
    public Map<String, Object> buildVotePageModel(String proposalId, String userId) {
        JSONObject bet = swedenQuery.getBetankande(proposalId, false);
        Map<String, Object> model = new HashMap<>();

        model.put("betankandeTitle", bet.getString("title"));
        model.put("betankandeId", proposalId.split("\\.")[0]);
        model.put("betankandeDate", "Planerad votering i riksdagen: " + bet.getString("date"));
        model.put("motionIds", bet.getJSONArray("motioner").toString());
        model.put("propIds", bet.getJSONArray("propositioner").toString());
        model.put("motionTitles", bet.getJSONArray("motioner_titles").toString());
        model.put("propTitles", bet.getJSONArray("propositioner_titles").toString());
        model.put("forslagTexts", bet.getJSONArray("forslag_titles").toString().replace("\\", "\\\\"));

        JSONArray alreadyVotedArray = new JSONArray();
        for (int i = 0; i < bet.getJSONArray("forslag_titles").length(); i++) {
            if (userId != null) {
                alreadyVotedArray.put(db.alreadyVoted(bet.getString("id") + ":" + i, userId) ? 1 : 0);
            } else {
                alreadyVotedArray.put(-1);
            }
        }
        model.put("alreadyVoted", alreadyVotedArray.toString());

        addAiSummary(model, bet);
        return model;
    }

    @Override
    public Map<String, Object> buildResultPageModel(String proposalId, String userId) {
        JSONObject bet = swedenQuery.getBetankande(proposalId, false);
        Map<String, Object> model = new HashMap<>();

        model.put("betankandeTitle", bet.getString("title"));
        model.put("betankandeId", proposalId.split("\\.")[0]);
        model.put("betankandeDate", "Planerad votering i riksdagen: " + bet.getString("date"));
        model.put("motionIds", bet.getJSONArray("motioner").toString());
        model.put("propIds", bet.getJSONArray("propositioner").toString());
        model.put("motionTitles", bet.getJSONArray("motioner_titles").toString());
        model.put("propTitles", bet.getJSONArray("propositioner_titles").toString());
        model.put("forslagTexts", bet.getJSONArray("forslag_titles").toString().replace("\\", "\\\\"));
        model.put("createdAt", bet.getString("created_at"));
        model.put("updatedAt", bet.getString("updated_at"));

        addAiSummary(model, bet);
        return model;
    }

    private void addAiSummary(Map<String, Object> model, JSONObject bet) {
        if (!bet.has("ai_summary")) return;
        JSONObject aiSummary = bet.getJSONObject("ai_summary");
        if (!aiSummary.has("summary")) return;

        String summary = aiSummary.getString("summary");
        String interestScore = Util.extractInterestScore(summary);
        model.put("interestScore", interestScore != null ? interestScore : "Inte tillgängligt");
        summary = Util.removeInterestScoreTag(summary);
        summary = summary.replace("<h1>", "<h1 class=\"text-3xl\">");
        summary = summary.replace("<h2>", "<h2 class=\"text-2xl\">");
        summary = Util.convertDashesToLists(summary);
        model.put("aiSummaryHtml", summary);

        if (aiSummary.has("ai_model")) model.put("ai_model", aiSummary.getString("ai_model"));
        if (aiSummary.has("stats"))    model.put("stats", aiSummary.getString("stats"));
        if (aiSummary.has("token_stats")) model.put("token_stats", aiSummary.getString("token_stats"));
    }

    // -------------------------------------------------------------------------
    // User voting
    // -------------------------------------------------------------------------

    @Override
    public boolean alreadyVoted(String proposalId, String userId) {
        return db.alreadyVoted(proposalId, userId);
    }

    @Override
    public String vote(String proposalId, String userId, boolean agreed,
                       String gender, Integer birthYear, String region, boolean verified) {
        return db.voteOnForslag(proposalId, userId, agreed, gender, birthYear, region, verified);
    }

    @Override
    public JSONObject getUserVoteCounts(String proposalId) {
        int[] votes = db.getUserVotes(proposalId);
        return new JSONObject().put("votesFor", votes[0]).put("votesAgainst", votes[1]);
    }

    @Override
    public List<Integer> getCategoryVotes(String proposalId, JSONObject categories) {
        return db.getCategoryUserVotes(proposalId, categories);
    }

    // -------------------------------------------------------------------------
    // Parliament vote data
    // -------------------------------------------------------------------------

    @Override
    public JSONObject getParliamentVoteCounts(String proposalId) {
        // proposalId format: "betankId:punkt"
        String betankId = proposalId.split(":")[0];
        int punkt = Integer.parseInt(proposalId.split(":")[1]);

        JSONObject bet = swedenQuery.getForslagVotes(betankId);
        if (bet == null) return null;

        JSONArray forslag = bet.getJSONArray("forslag_votes");
        JSONObject result = new JSONObject();
        result.put("votesFor", forslag.getJSONArray(punkt).getString(0));
        result.put("votesAgainst", forslag.getJSONArray(punkt).getString(1));
        result.put("votesAbstain", forslag.getJSONArray(punkt).getString(2));
        result.put("votesAbsent", forslag.getJSONArray(punkt).getString(3));
        return result;
    }

    @Override
    public JSONObject getMemberVotes(String proposalId) {
        // proposalId format: "betankId:punkt"
        String betankId = proposalId.split(":")[0];
        int punkt = Integer.parseInt(proposalId.split(":")[1]);
        JSONObject raw = swedenQuery.getLedamotVotes(betankId, punkt);
        if (raw == null) return null;
        JSONObject result = new JSONObject();
        result.put("ledamotVotes", raw.getJSONArray("ledamot_votes"));
        return result;
    }

    // -------------------------------------------------------------------------
    // Highlights management
    // -------------------------------------------------------------------------

    @Override
    public List<JSONObject> getAllHighlightDetails() {
        return BetankandeQuery.getAllHighlightIds().stream()
                .map(id -> swedenQuery.getBetankande(id, true))
                .toList();
    }

    @Override
    public void addHighlight(String proposalId) {
        BetankandeQuery.setHighlighted(proposalId, true);
    }

    @Override
    public void removeHighlight(String proposalId) {
        BetankandeQuery.setHighlighted(proposalId, false);
    }

    // -------------------------------------------------------------------------
    // Config
    // -------------------------------------------------------------------------

    @Override
    public ParliamentConfig getConfig() {
        return CONFIG;
    }

    // -------------------------------------------------------------------------
    // Sweden-specific helpers (called directly from routes, not via interface)
    // -------------------------------------------------------------------------

    public String encodeId(String id) {
        return URLEncoder.encode(id, StandardCharsets.UTF_8);
    }

    public SwedenProposalQuery getSwedenQuery() {
        return swedenQuery;
    }

    public DbHandler getDb() {
        return db;
    }
}
