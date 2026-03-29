package com.direkt_company.app.parliament.eu;

import com.direkt_company.app.DbHandler;
import com.direkt_company.app.fixtures.EuFixtures;
import com.direkt_company.app.fixtures.SwedenFixtures;
import com.direkt_company.app.query.BetankandeQuery;
import com.direkt_company.app.query.eu.EuProposalQuery;
import com.direkt_company.app.query.eu.MepQuery;
import org.json.JSONArray;
import org.json.JSONObject;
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
 * Unit tests for EuParliament.
 *
 * Static mocks are opened per-test via try-with-resources (the pattern recommended by Mockito).
 * This prevents "already registered in current thread" errors that arise when a
 * @BeforeEach-opened mock is not closed if any close() call throws.
 *
 * Run with: mvn -pl server test -Dgroups=eu
 */
@Tag("eu")
@ExtendWith(MockitoExtension.class)
class EuParliamentTest {

    @Mock DbHandler db;

    EuParliament parliament() {
        return new EuParliament(db);
    }

    // ------------------------------------------------------------------
    // Config
    // ------------------------------------------------------------------

    @Test
    void getConfig_nameIsEu() {
        assertEquals("eu", parliament().getConfig().name);
    }

    // ------------------------------------------------------------------
    // Proposals listing
    // ------------------------------------------------------------------

    @Test
    void getSortedProposals_delegatesToEuProposalQuery() {
        try (MockedStatic<EuProposalQuery> euMock = mockStatic(EuProposalQuery.class)) {
            euMock.when(() -> EuProposalQuery.getSortedEuGroups("date", true, 0, ""))
                  .thenReturn(EuFixtures.sortedGroupsResponse());

            JSONArray result = parliament().getSortedProposals("date", true, 0, "");

            assertNotNull(result);
            assertEquals(1, result.length());
            assertEquals(EuFixtures.GROUP_ID, result.getJSONObject(0).getString("id"));
        }
    }

    // ------------------------------------------------------------------
    // User voting
    // ------------------------------------------------------------------

    @Test
    void alreadyVoted_false_whenNotInDb() {
        when(db.alreadyVoted(EuFixtures.VOTE_ID, "user1")).thenReturn(false);
        assertFalse(parliament().alreadyVoted(EuFixtures.VOTE_ID, "user1"));
    }

    @Test
    void alreadyVoted_true_whenFoundInDb() {
        when(db.alreadyVoted(EuFixtures.VOTE_ID, "user1")).thenReturn(true);
        assertTrue(parliament().alreadyVoted(EuFixtures.VOTE_ID, "user1"));
    }

    @Test
    void vote_success_returnsEnglishMessage() {
        when(db.voteOnForslag(anyString(), anyString(), anyBoolean(),
                              any(), any(), any(), anyBoolean()))
                .thenReturn("Röstade för beslut");

        String message = parliament().vote(EuFixtures.VOTE_ID, "user1",
                                           true, "F", 1988, "DE", true);

        assertEquals("Voted successfully.", message);
    }

    @Test
    void vote_duplicate_returnsEnglishMessage() {
        when(db.voteOnForslag(anyString(), anyString(), anyBoolean(),
                              any(), any(), any(), anyBoolean()))
                .thenReturn("Du har redan röstat på det här förslaget.");

        String message = parliament().vote(EuFixtures.VOTE_ID, "user1",
                                           true, null, null, null, false);

        assertEquals("You've already voted on this proposal.", message);
    }

    @Test
    void vote_delegatesToDbHandler() {
        when(db.voteOnForslag(EuFixtures.VOTE_ID, "user1", true, "F", 1988, "DE", true))
                .thenReturn("Röstade för beslut");

        parliament().vote(EuFixtures.VOTE_ID, "user1", true, "F", 1988, "DE", true);

        verify(db).voteOnForslag(EuFixtures.VOTE_ID, "user1", true, "F", 1988, "DE", true);
    }

    @Test
    void getUserVoteCounts_keysAreEnglish() {
        when(db.getUserVotes(EuFixtures.VOTE_ID)).thenReturn(new int[]{20, 8});

        JSONObject result = parliament().getUserVoteCounts(EuFixtures.VOTE_ID);

        assertNotNull(result);
        assertTrue(result.has("for"),     "EU getUserVoteCounts must have 'for' key");
        assertTrue(result.has("against"), "EU getUserVoteCounts must have 'against' key");
        assertFalse(result.has("votesFor"), "EU must NOT use Swedish 'votesFor' key");
        assertEquals(20, result.getInt("for"));
        assertEquals(8,  result.getInt("against"));
    }

    // ------------------------------------------------------------------
    // Parliament (MEP) votes
    // ------------------------------------------------------------------

    @Test
    void getParliamentVoteCounts_returnsNull() {
        // EU design: parliament counts are embedded in the proposals JSON
        assertNull(parliament().getParliamentVoteCounts(EuFixtures.VOTE_ID));
    }

    @Test
    void getMemberVotes_returnsMepStructure() {
        try (MockedStatic<MepQuery> mepMock = mockStatic(MepQuery.class)) {
            mepMock.when(() -> MepQuery.getMepVotesForVoteId(EuFixtures.VOTE_ID))
                   .thenReturn(EuFixtures.mepVotesResponse());

            JSONObject result = parliament().getMemberVotes(EuFixtures.VOTE_ID);

            assertNotNull(result);
            assertTrue(result.has("for"),        "must have 'for' key");
            assertTrue(result.has("against"),    "must have 'against' key");
            assertTrue(result.has("abstention"), "must have 'abstention' key");
            assertFalse(result.has("ledamotVotes"),
                    "EU getMemberVotes must NOT use Swedish 'ledamotVotes' key");
        }
    }

    @Test
    void getMemberVotes_forArrayContainsMepData() {
        try (MockedStatic<MepQuery> mepMock = mockStatic(MepQuery.class)) {
            mepMock.when(() -> MepQuery.getMepVotesForVoteId(EuFixtures.VOTE_ID))
                   .thenReturn(EuFixtures.mepVotesResponse());

            JSONObject result = parliament().getMemberVotes(EuFixtures.VOTE_ID);

            JSONArray forVotes = result.getJSONArray("for");
            assertEquals(1, forVotes.length());
            assertEquals(EuFixtures.MEP_ID, forVotes.getJSONObject(0).getString("mep_id"));
        }
    }

    // ------------------------------------------------------------------
    // Highlights
    // ------------------------------------------------------------------

    @Test
    void addHighlight_callsBetankandeQueryWithTrue() {
        try (MockedStatic<BetankandeQuery> betankMock = mockStatic(BetankandeQuery.class)) {
            parliament().addHighlight(EuFixtures.GROUP_ID);
            betankMock.verify(() -> BetankandeQuery.setHighlighted(EuFixtures.GROUP_ID, true));
        }
    }

    @Test
    void removeHighlight_callsBetankandeQueryWithFalse() {
        try (MockedStatic<BetankandeQuery> betankMock = mockStatic(BetankandeQuery.class)) {
            parliament().removeHighlight(EuFixtures.GROUP_ID);
            betankMock.verify(() -> BetankandeQuery.setHighlighted(EuFixtures.GROUP_ID, false));
        }
    }

    @Test
    void getHighlightedUpcoming_mapsToJsonList() {
        var list = SwedenFixtures.betankandeList(2, true);
        try (MockedStatic<BetankandeQuery> betankMock = mockStatic(BetankandeQuery.class)) {
            betankMock.when(() -> BetankandeQuery.getHighlightedUpcoming(3)).thenReturn(list);

            List<JSONObject> result = parliament().getHighlightedUpcoming();

            assertNotNull(result);
            assertFalse(result.isEmpty());
            assertTrue(result.get(0).has("id"));
            assertTrue(result.get(0).has("title"));
        }
    }

    @Test
    void getHighlightedFinished_mapsToJsonList() {
        var list = SwedenFixtures.betankandeList(1, false);
        try (MockedStatic<BetankandeQuery> betankMock = mockStatic(BetankandeQuery.class)) {
            betankMock.when(() -> BetankandeQuery.getHighlightedFinished(3)).thenReturn(list);

            List<JSONObject> result = parliament().getHighlightedFinished();

            assertNotNull(result);
            assertEquals(1, result.size());
        }
    }

    // ------------------------------------------------------------------
    // Category votes
    // ------------------------------------------------------------------

    @Test
    void getCategoryVotes_delegatesToDbHandler() {
        JSONObject categories = new JSONObject().put("Kön", new JSONArray().put("F"));
        when(db.getCategoryUserVotes(EuFixtures.VOTE_ID, categories)).thenReturn(List.of(5, 2));

        List<Integer> result = parliament().getCategoryVotes(EuFixtures.VOTE_ID, categories);

        assertEquals(List.of(5, 2), result);
    }
}
