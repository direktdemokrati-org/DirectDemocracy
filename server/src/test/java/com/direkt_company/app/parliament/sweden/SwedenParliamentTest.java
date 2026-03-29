package com.direkt_company.app.parliament.sweden;

import com.direkt_company.app.DbHandler;
import com.direkt_company.app.fixtures.SwedenFixtures;
import com.direkt_company.app.query.BetankandeQuery;
import com.direkt_company.app.query.sweden.SwedenProposalQuery;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SwedenParliament.
 * Run with: mvn -pl server test -Dgroups=sweden
 */
@Tag("sweden")
@ExtendWith(MockitoExtension.class)
class SwedenParliamentTest {

    @Mock DbHandler db;
    @Mock SwedenProposalQuery swedenQuery;

    SwedenParliament parliament;

    @BeforeEach
    void setUp() {
        parliament = new SwedenParliament(db, swedenQuery);
    }

    // ------------------------------------------------------------------
    // Config
    // ------------------------------------------------------------------

    @Test
    void getConfig_nameIsSweden() {
        assertEquals("sweden", parliament.getConfig().name);
    }

    // ------------------------------------------------------------------
    // Voting
    // ------------------------------------------------------------------

    @Test
    void vote_success_returnsSwedishConfirmation() {
        when(db.voteOnForslag(anyString(), anyString(), anyBoolean(),
                              any(), any(), any(), anyBoolean()))
                .thenReturn("Röstade för beslut");

        String message = parliament.vote(SwedenFixtures.PROPOSAL_ID, "user1",
                                         true, "man", 1985, "Stockholm", true);

        assertEquals("Röstade för beslut", message);
    }

    @Test
    void vote_duplicate_returnsSwedishAlreadyVotedMessage() {
        when(db.voteOnForslag(anyString(), anyString(), anyBoolean(),
                              any(), any(), any(), anyBoolean()))
                .thenReturn("Du har redan röstat på det här förslaget.");

        String message = parliament.vote(SwedenFixtures.PROPOSAL_ID, "user1",
                                         true, null, null, null, false);

        assertEquals("Du har redan röstat på det här förslaget.", message);
    }

    @Test
    void alreadyVoted_delegatesToDbHandler() {
        when(db.alreadyVoted(SwedenFixtures.PROPOSAL_ID, "user1")).thenReturn(false);
        when(db.alreadyVoted(SwedenFixtures.PROPOSAL_ID, "user2")).thenReturn(true);

        assertFalse(parliament.alreadyVoted(SwedenFixtures.PROPOSAL_ID, "user1"));
        assertTrue(parliament.alreadyVoted(SwedenFixtures.PROPOSAL_ID, "user2"));
    }

    @Test
    void getUserVoteCounts_returnsSwedishVoteKeys() {
        when(db.getUserVotes(SwedenFixtures.PROPOSAL_ID)).thenReturn(new int[]{42, 18});

        JSONObject result = parliament.getUserVoteCounts(SwedenFixtures.PROPOSAL_ID);

        assertNotNull(result);
        assertEquals(42, result.getInt("votesFor"));
        assertEquals(18, result.getInt("votesAgainst"));
    }

    // ------------------------------------------------------------------
    // Proposals listing
    // ------------------------------------------------------------------

    @Test
    void getSortedProposals_delegatesToSwedenQuery() {
        when(swedenQuery.getSortedBetanks("date", true, 0, ""))
                .thenReturn(SwedenFixtures.sortedBetanksResponse());

        var result = parliament.getSortedProposals("date", true, 0, "");

        assertNotNull(result);
        assertEquals(1, result.length());
        assertEquals(SwedenFixtures.BETANK_ID, result.getJSONObject(0).getString("id"));
        verify(swedenQuery).getSortedBetanks("date", true, 0, "");
    }

    // ------------------------------------------------------------------
    // Parliament (Riksdagen) vote counts
    // ------------------------------------------------------------------

    @Test
    void getParliamentVoteCounts_parsesColonSeparatedId() {
        when(swedenQuery.getForslagVotes("hc01nu20"))
                .thenReturn(SwedenFixtures.forslagVotesResponse());

        JSONObject result = parliament.getParliamentVoteCounts("hc01nu20:0");

        assertNotNull(result);
        assertEquals("150", result.getString("votesFor"));
        assertEquals("100", result.getString("votesAgainst"));
        assertEquals("10",  result.getString("votesAbstain"));
        assertEquals("40",  result.getString("votesAbsent"));
        // Verify betankId was parsed correctly (not the full "betankId:punkt")
        verify(swedenQuery).getForslagVotes("hc01nu20");
    }

    @Test
    void getParliamentVoteCounts_differentPunktIndex() {
        // Point index 2 — returns third row in forslag_votes array
        var threeRowResponse = new org.json.JSONObject();
        var rows = new org.json.JSONArray();
        rows.put(new org.json.JSONArray().put("10").put("5").put("0").put("1"));   // punkt 0
        rows.put(new org.json.JSONArray().put("20").put("10").put("1").put("2"));  // punkt 1
        rows.put(new org.json.JSONArray().put("30").put("15").put("2").put("3"));  // punkt 2
        threeRowResponse.put("forslag_votes", rows);

        when(swedenQuery.getForslagVotes("abc99")).thenReturn(threeRowResponse);

        JSONObject result = parliament.getParliamentVoteCounts("abc99:2");

        assertEquals("30", result.getString("votesFor"));
        assertEquals("15", result.getString("votesAgainst"));
    }

    @Test
    void getParliamentVoteCounts_nullQueryResult_returnsNull() {
        when(swedenQuery.getForslagVotes(anyString())).thenReturn(null);

        JSONObject result = parliament.getParliamentVoteCounts("hc01nu20:0");

        assertNull(result);
    }

    // ------------------------------------------------------------------
    // Member (ledamot) votes
    // ------------------------------------------------------------------

    @Test
    void getMemberVotes_parsesColonSeparatedId() {
        when(swedenQuery.getLedamotVotes("hc01nu20", 0))
                .thenReturn(SwedenFixtures.rawLedamotVotesResponse());
        when(swedenQuery.getLedamotVotes("abc99", 3))
                .thenReturn(SwedenFixtures.rawLedamotVotesResponse());

        parliament.getMemberVotes("hc01nu20:0");
        parliament.getMemberVotes("abc99:3");

        verify(swedenQuery).getLedamotVotes("hc01nu20", 0);
        verify(swedenQuery).getLedamotVotes("abc99", 3);
    }

    @Test
    void getMemberVotes_hasLedamotVotesKey() {
        when(swedenQuery.getLedamotVotes("hc01nu20", 0))
                .thenReturn(SwedenFixtures.rawLedamotVotesResponse());

        JSONObject result = parliament.getMemberVotes(SwedenFixtures.PROPOSAL_ID);

        assertNotNull(result);
        assertTrue(result.has("ledamotVotes"),
                "Sweden getMemberVotes must expose 'ledamotVotes' key for frontend");
        assertEquals(1, result.getJSONArray("ledamotVotes").length());
    }

    @Test
    void getMemberVotes_nullQueryResult_returnsNull() {
        when(swedenQuery.getLedamotVotes(anyString(), anyInt())).thenReturn(null);

        JSONObject result = parliament.getMemberVotes(SwedenFixtures.PROPOSAL_ID);

        assertNull(result);
    }

    // ------------------------------------------------------------------
    // Highlights
    // ------------------------------------------------------------------

    @Test
    void addHighlight_callsBetankandeQueryWithTrue() {
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            parliament.addHighlight(SwedenFixtures.BETANK_ID);
            bet.verify(() -> BetankandeQuery.setHighlighted(SwedenFixtures.BETANK_ID, true));
        }
    }

    @Test
    void removeHighlight_callsBetankandeQueryWithFalse() {
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            parliament.removeHighlight(SwedenFixtures.BETANK_ID);
            bet.verify(() -> BetankandeQuery.setHighlighted(SwedenFixtures.BETANK_ID, false));
        }
    }

    @Test
    void getHighlightedUpcoming_mapsToJsonList() {
        var list = SwedenFixtures.betankandeList(2, true);
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            bet.when(() -> BetankandeQuery.getHighlightedUpcoming(3)).thenReturn(list);

            List<JSONObject> result = parliament.getHighlightedUpcoming();

            assertNotNull(result);
            assertEquals(2, result.size());
            assertTrue(result.get(0).has("id"));
            assertTrue(result.get(0).has("title"));
            assertTrue(result.get(0).getBoolean("upcoming"));
        }
    }

    @Test
    void getHighlightedFinished_mapsToJsonList() {
        var list = SwedenFixtures.betankandeList(1, false);
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            bet.when(() -> BetankandeQuery.getHighlightedFinished(3)).thenReturn(list);

            List<JSONObject> result = parliament.getHighlightedFinished();

            assertNotNull(result);
            assertEquals(1, result.size());
            assertFalse(result.get(0).getBoolean("upcoming"));
        }
    }

    // ------------------------------------------------------------------
    // Category votes
    // ------------------------------------------------------------------

    @Test
    void getCategoryVotes_delegatesToDbHandler() {
        org.json.JSONObject categories = new org.json.JSONObject()
                .put("Kön", new org.json.JSONArray().put("Man"));
        when(db.getCategoryUserVotes(SwedenFixtures.PROPOSAL_ID, categories))
                .thenReturn(List.of(7, 3));

        List<Integer> result = parliament.getCategoryVotes(SwedenFixtures.PROPOSAL_ID, categories);

        assertEquals(List.of(7, 3), result);
    }
}
