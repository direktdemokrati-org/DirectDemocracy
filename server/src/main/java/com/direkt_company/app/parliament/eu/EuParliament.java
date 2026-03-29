package com.direkt_company.app.parliament.eu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

import com.direkt_company.app.DbHandler;
import com.direkt_company.app.model.base.Betankande;
import com.direkt_company.app.parliament.Parliament;
import com.direkt_company.app.parliament.ParliamentConfig;
import com.direkt_company.app.query.BetankandeQuery;
import com.direkt_company.app.query.ProposalQuery;
import com.direkt_company.app.query.eu.EuProposalQuery;
import com.direkt_company.app.query.eu.MepQuery;

public class EuParliament implements Parliament {

    private final DbHandler db;

    private static final ParliamentConfig CONFIG = new ParliamentConfig(
        "eu",
        "/upcoming-proposals",
        "/finished-votes",
        "/vote/:id",
        "/result/:id"
    );

    public EuParliament(DbHandler db) {
        this.db = db;
    }

    // -------------------------------------------------------------------------
    // Listings
    // -------------------------------------------------------------------------

    @Override
    public JSONArray getSortedProposals(String sortOption, boolean upcoming, int offset, String searchTerm) {
        return EuProposalQuery.getSortedEuGroups(sortOption, upcoming, offset, searchTerm);
    }

    // -------------------------------------------------------------------------
    // Home page highlights
    // -------------------------------------------------------------------------

    @Override
    public List<JSONObject> getHighlightedUpcoming() {
        return betankandenToJsonList(BetankandeQuery.getHighlightedUpcoming(3));
    }

    @Override
    public List<JSONObject> getHighlightedFinished() {
        return betankandenToJsonList(BetankandeQuery.getHighlightedFinished(3));
    }

    private List<JSONObject> betankandenToJsonList(List<Betankande> betankanden) {
        List<JSONObject> list = new ArrayList<>();
        for (Betankande b : betankanden) {
            JSONObject obj = new JSONObject();
            obj.put("id", b.getId());
            obj.put("title", b.getTitle());
            obj.put("date", b.getDate());
            list.add(obj);
        }
        return list;
    }

    // -------------------------------------------------------------------------
    // Page model building
    // -------------------------------------------------------------------------

    @Override
    public boolean isUpcoming(String proposalId) {
        return !ProposalQuery.hasMethod(proposalId);
    }

    @Override
    public Map<String, Object> buildVotePageModel(String proposalId, String userId) {
        JSONObject group = EuProposalQuery.getProposalGroup(proposalId);
        JSONArray proposals = group.getJSONArray("proposals");

        Map<String, Object> model = new HashMap<>();
        model.put("groupId", group.getString("groupId"));
        model.put("proposalsJson", proposals.toString());
        model.put("docUrls", group.get("docUrls"));

        JSONArray alreadyVotedArray = new JSONArray();
        for (Object prop : proposals) {
            JSONObject jProp = (JSONObject) prop;
            if (userId != null) {
                alreadyVotedArray.put(alreadyVoted(jProp.getString("vote_id"), userId) ? 1 : 0);
            } else {
                alreadyVotedArray.put(-1);
            }
        }
        model.put("alreadyVoted", alreadyVotedArray.toString());
        return model;
    }

    @Override
    public Map<String, Object> buildResultPageModel(String proposalId, String userId) {
        JSONObject group = EuProposalQuery.getProposalGroup(proposalId);
        JSONArray proposals = group.getJSONArray("proposals");

        JSONObject userVotes = new JSONObject();
        for (Object prop : proposals) {
            String voteId = ((JSONObject) prop).getString("vote_id");
            int[] v = db.getUserVotes(proposalId);
            userVotes.put(voteId, new JSONObject().put("for", v[0]).put("against", v[1]));
        }

        Map<String, Object> model = new HashMap<>();
        model.put("groupId", group.getString("groupId"));
        model.put("proposalsJson", proposals.toString());
        model.put("docUrls", group.get("docUrls"));
        model.put("userVotes", userVotes.toString());
        return model;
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
        // Delegate to DbHandler (same JDBC logic used by Sweden) and translate to English.
        String result = db.voteOnForslag(proposalId, userId, agreed, gender, birthYear, region, verified);
        return switch (result) {
            case "Röstade för beslut"                          -> "Voted successfully.";
            case "Du har redan röstat på det här förslaget."   -> "You've already voted on this proposal.";
            default -> result;
        };
    }

    @Override
    public JSONObject getUserVoteCounts(String proposalId) {
        int[] v = db.getUserVotes(proposalId);
        return new JSONObject().put("for", v[0]).put("against", v[1]);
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
        // For EU, aggregate counts are part of the proposals JSON in the page model.
        // Per-MEP data is available via getMemberVotes / the /mep-votes/:id endpoint.
        return null;
    }

    @Override
    public JSONObject getMemberVotes(String proposalId) {
        return MepQuery.getMepVotesForVoteId(proposalId);
    }

    // -------------------------------------------------------------------------
    // Highlights management
    // -------------------------------------------------------------------------

    @Override
    public List<JSONObject> getAllHighlightDetails() {
        List<String> groupIds = BetankandeQuery.getAllHighlightIds();
        List<JSONObject> result = new ArrayList<>();
        for (String groupId : groupIds) {
            JSONObject group = EuProposalQuery.getProposalGroup(groupId);
            JSONArray proposals = group.getJSONArray("proposals");
            if (proposals.length() > 0) {
                JSONObject detail = new JSONObject();
                detail.put("id", groupId);
                detail.put("title", proposals.getJSONObject(0).getString("title"));
                result.add(detail);
            }
        }
        return result;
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
}
