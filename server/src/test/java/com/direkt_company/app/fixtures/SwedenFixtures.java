package com.direkt_company.app.fixtures;

import com.direkt_company.app.model.base.Betankande;
import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.Date;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Static factory methods for Sweden-specific test data.
 * All data is synthetic — no real Riksdagen data is used.
 */
public class SwedenFixtures {

    public static final String BETANK_ID   = "hc01nu20";
    public static final String PROPOSAL_ID = "hc01nu20:0"; // betankId:punkt

    public static JSONArray sortedBetanksResponse() {
        JSONObject b = new JSONObject();
        b.put("id",    BETANK_ID);
        b.put("title", "Betänkande om testfrågan");
        b.put("date",  "2026-03-01");
        b.put("length", 2);
        b.put("votes",  15);
        b.put("interestScore", JSONObject.NULL);
        return new JSONArray().put(b);
    }

    /**
     * Matches what SwedenParliament.getMemberVotes() returns after renaming the key:
     * { "ledamotVotes": [ {...} ] }
     */
    public static JSONObject memberVotesResponse() {
        JSONObject ledamot = new JSONObject();
        ledamot.put("vote",          "yes");
        ledamot.put("punkt",         0);
        ledamot.put("intressentId",  "0123456789");
        ledamot.put("name",          "Anna Andersson");
        ledamot.put("profilePicUrl", "https://example.com/anna.jpg");
        ledamot.put("kon",           "kvinna");
        ledamot.put("parti",         "S");
        ledamot.put("fodd",          1975);
        ledamot.put("valkrets",      "Stockholm");

        JSONObject result = new JSONObject();
        result.put("ledamotVotes", new JSONArray().put(ledamot));
        return result;
    }

    /**
     * Raw result from SwedenProposalQuery.getLedamotVotes() before key rename.
     */
    public static JSONObject rawLedamotVotesResponse() {
        JSONObject ledamot = new JSONObject();
        ledamot.put("vote",          "yes");
        ledamot.put("punkt",         0);
        ledamot.put("intressentId",  "0123456789");
        ledamot.put("name",          "Anna Andersson");
        ledamot.put("profilePicUrl", "https://example.com/anna.jpg");
        ledamot.put("kon",           "kvinna");
        ledamot.put("parti",         "S");
        ledamot.put("fodd",          1975);
        ledamot.put("valkrets",      "Stockholm");

        JSONObject result = new JSONObject();
        result.put("ledamot_votes", new JSONArray().put(ledamot));
        return result;
    }

    /**
     * Format: { "forslag_votes": [ ["for","against","abstain","absent"], ... ] }
     * One row per punkt.
     */
    public static JSONObject forslagVotesResponse() {
        JSONArray row = new JSONArray()
                .put("150").put("100").put("10").put("40");
        return new JSONObject().put("forslag_votes", new JSONArray().put(row));
    }

    /**
     * Returns a list of mocked Betankande entities with stubbed getters.
     * Uses Mockito.mock to avoid Ebean enhancement requirements.
     */
    public static List<Betankande> betankandeList(int count, boolean upcoming) {
        return IntStream.range(0, count).mapToObj(i -> {
            Betankande b = mock(Betankande.class);
            when(b.getId()).thenReturn("bet" + i);
            when(b.getTitle()).thenReturn("Betänkande " + i);
            lenient().when(b.isUpcoming()).thenReturn(upcoming);
            when(b.getDate()).thenReturn(Date.valueOf("2026-03-01"));
            lenient().when(b.getHumanId()).thenReturn("HID" + i);
            lenient().when(b.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
            lenient().when(b.getUpdatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
            return b;
        }).toList();
    }
}
