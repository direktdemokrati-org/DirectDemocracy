package com.direkt_company.app.fixtures;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Static factory methods for EU parliament test data.
 * All data is synthetic — no real EP data is used.
 */
public class EuFixtures {

    public static final String VOTE_ID  = "MTG-PL-2026-01-22-DEC-183021";
    public static final String GROUP_ID = "GROUP-2026-01-22-183021";
    public static final String MEP_ID   = "MEP-5001";

    /**
     * Matches the structure returned by MepQuery.getMepVotesForVoteId():
     * { "for": [...], "against": [...], "abstention": [...] }
     */
    public static JSONObject mepVotesResponse() {
        JSONObject mep = new JSONObject();
        mep.put("mep_id",            MEP_ID);
        mep.put("vote_type",         "for");
        mep.put("name",              "Marie Dupont");
        mep.put("gender",            "F");
        mep.put("bday",              1972);
        mep.put("country",           "FR");
        mep.put("eu_party",          "Renew Europe");
        mep.put("eu_party_abbr",     "RE");
        mep.put("country_party",     "MoDem");
        mep.put("country_party_abbr","MoDem");
        mep.put("profile_pic_url",   "https://example.com/marie.jpg");

        JSONObject result = new JSONObject();
        result.put("for",        new JSONArray().put(mep));
        result.put("against",    new JSONArray());
        result.put("abstention", new JSONArray());
        return result;
    }

    /**
     * Matches the structure returned by EuProposalQuery.getProposalGroup():
     * { "groupId": "...", "proposals": [...], "docUrls": [...] }
     */
    public static JSONObject proposalGroupResponse() {
        JSONObject proposal = new JSONObject();
        proposal.put("id",             VOTE_ID);
        proposal.put("vote_id",        VOTE_ID);
        proposal.put("betankande_id",  GROUP_ID);
        proposal.put("title",          "Resolution on climate action");
        proposal.put("outcome",        "ADOPTED");
        proposal.put("votes_for",      412);
        proposal.put("votes_against",  140);
        proposal.put("votes_abstentions", 25);
        proposal.put("method",         "RCV");

        JSONObject group = new JSONObject();
        group.put("groupId",         GROUP_ID);
        group.put("proposals",       new JSONArray().put(proposal));
        group.put("docUrls",         new JSONArray().put("https://europarl.europa.eu/doc/183021"));
        group.put("upcomingVoteIds", new JSONArray());
        return group;
    }

    /**
     * Matches the structure returned by EuProposalQuery.getSortedEuGroups():
     * JSONArray of group summary objects.
     */
    public static JSONArray sortedGroupsResponse() {
        JSONObject row = new JSONObject();
        row.put("id",     GROUP_ID);
        row.put("title",  "Resolution on climate action");
        row.put("date",   "2026-01-22");
        row.put("length", 1);
        row.put("votes",  28);
        return new JSONArray().put(row);
    }
}
