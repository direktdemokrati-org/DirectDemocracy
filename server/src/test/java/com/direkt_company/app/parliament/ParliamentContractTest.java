package com.direkt_company.app.parliament;

import com.direkt_company.app.DbHandler;
import com.direkt_company.app.fixtures.SwedenFixtures;
import com.direkt_company.app.parliament.eu.EuParliament;
import com.direkt_company.app.parliament.sweden.SwedenParliament;
import com.direkt_company.app.query.BetankandeQuery;
import com.direkt_company.app.query.eu.EuProposalQuery;
import com.direkt_company.app.query.eu.MepQuery;
import com.direkt_company.app.query.sweden.SwedenProposalQuery;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Parliament contract tests — the same assertions run against every parliament
 * implementation. Adding a new parliament means adding one entry to parliaments().
 *
 * Run with: mvn -pl server test -DexcludedGroups="sweden,eu"
 */
@Tag("common")
class ParliamentContractTest {

    // ------------------------------------------------------------------
    // Factory — one Named<Parliament> per implementation
    // ------------------------------------------------------------------

    static Stream<Named<Parliament>> parliaments() {
        return Stream.of(
                Named.of("SwedenParliament", buildSweden()),
                Named.of("EuParliament",     buildEu())
        );
    }

    static Parliament buildSweden() {
        DbHandler db             = mock(DbHandler.class);
        SwedenProposalQuery query = mock(SwedenProposalQuery.class);

        when(db.getUserVotes(anyString())).thenReturn(new int[]{10, 5});
        when(db.alreadyVoted(anyString(), anyString())).thenReturn(false);
        when(db.voteOnForslag(anyString(), anyString(), anyBoolean(),
                              any(), any(), any(), anyBoolean()))
                .thenReturn("Röstade för beslut");
        when(query.getSortedBetanks(anyString(), anyBoolean(), anyInt(), anyString()))
                .thenReturn(SwedenFixtures.sortedBetanksResponse());
        when(query.getLedamotVotes(anyString(), anyInt()))
                .thenReturn(SwedenFixtures.rawLedamotVotesResponse());

        return new SwedenParliament(db, query);
    }

    static Parliament buildEu() {
        DbHandler db = mock(DbHandler.class);
        when(db.getUserVotes(anyString())).thenReturn(new int[]{20, 8});
        return new EuParliament(db);
    }

    // ------------------------------------------------------------------
    // Helpers — proposal ID is format-specific per parliament
    // ------------------------------------------------------------------

    private static String proposalId(Parliament p) {
        return "sweden".equals(p.getConfig().name)
                ? SwedenFixtures.PROPOSAL_ID
                : "MTG-PL-2026-01-22-DEC-183021";
    }

    // ------------------------------------------------------------------
    // Contract tests
    // ------------------------------------------------------------------

    @ParameterizedTest
    @MethodSource("parliaments")
    void getConfig_returnsNonNullName(Parliament parliament) {
        assertNotNull(parliament.getConfig());
        assertFalse(parliament.getConfig().name.isBlank());
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getConfig_voteUrlContainsId(Parliament parliament) {
        String url = parliament.getConfig().voteUrl("someId");
        assertTrue(url.contains("someId"), "voteUrl must interpolate the id: " + url);
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getConfig_resultUrlContainsId(Parliament parliament) {
        String url = parliament.getConfig().resultUrl("someId");
        assertTrue(url.contains("someId"), "resultUrl must interpolate the id: " + url);
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getHighlightedUpcoming_returnsList(Parliament parliament) {
        var list = SwedenFixtures.betankandeList(2, true);
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            bet.when(() -> BetankandeQuery.getHighlightedUpcoming(3)).thenReturn(list);

            List<JSONObject> result = parliament.getHighlightedUpcoming();

            assertNotNull(result);
            assertFalse(result.isEmpty());
        }
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getHighlightedFinished_returnsList(Parliament parliament) {
        var list = SwedenFixtures.betankandeList(1, false);
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            bet.when(() -> BetankandeQuery.getHighlightedFinished(3)).thenReturn(list);

            List<JSONObject> result = parliament.getHighlightedFinished();

            assertNotNull(result);
        }
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getUserVoteCounts_returnsJsonWithAtLeastTwoKeys(Parliament parliament) {
        JSONObject result = parliament.getUserVoteCounts(proposalId(parliament));

        assertNotNull(result);
        assertTrue(result.length() >= 2,
                "getUserVoteCounts must return at least 2 keys, got: " + result.keySet());
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getSortedProposals_returnsArray(Parliament parliament) {
        if ("eu".equals(parliament.getConfig().name)) {
            // EU delegates to static EuProposalQuery
            try (MockedStatic<EuProposalQuery> euMock = mockStatic(EuProposalQuery.class)) {
                euMock.when(() -> EuProposalQuery.getSortedEuGroups(anyString(), anyBoolean(), anyInt(), anyString()))
                      .thenReturn(new JSONArray().put(new JSONObject().put("id", "g1").put("title", "T")));
                assertNotNull(parliament.getSortedProposals("date", true, 0, ""));
            }
        } else {
            // Sweden uses the injected SwedenProposalQuery mock (already stubbed in buildSweden())
            assertNotNull(parliament.getSortedProposals("date", true, 0, ""));
        }
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void addHighlight_callsSetHighlighted(Parliament parliament) {
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            parliament.addHighlight("some-id");
            bet.verify(() -> BetankandeQuery.setHighlighted("some-id", true));
        }
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void removeHighlight_callsSetHighlighted(Parliament parliament) {
        try (MockedStatic<BetankandeQuery> bet = mockStatic(BetankandeQuery.class)) {
            parliament.removeHighlight("some-id");
            bet.verify(() -> BetankandeQuery.setHighlighted("some-id", false));
        }
    }

    @ParameterizedTest
    @MethodSource("parliaments")
    void getMemberVotes_returnsJsonWithMemberData(Parliament parliament) {
        if ("eu".equals(parliament.getConfig().name)) {
            try (MockedStatic<MepQuery> mepMock = mockStatic(MepQuery.class)) {
                mepMock.when(() -> MepQuery.getMepVotesForVoteId(anyString()))
                       .thenReturn(new JSONObject()
                               .put("for",        new JSONArray())
                               .put("against",    new JSONArray())
                               .put("abstention", new JSONArray()));
                JSONObject result = parliament.getMemberVotes(proposalId(parliament));
                assertNotNull(result);
                assertTrue(result.has("for"), "EU getMemberVotes must have 'for' key");
            }
        } else {
            // Sweden: SwedenProposalQuery mock is already stubbed in buildSweden()
            JSONObject result = parliament.getMemberVotes(proposalId(parliament));
            assertNotNull(result);
            assertTrue(result.has("ledamotVotes"), "Sweden getMemberVotes must have 'ledamotVotes' key");
        }
    }
}
