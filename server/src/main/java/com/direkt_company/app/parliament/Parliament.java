package com.direkt_company.app.parliament;

import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Common interface for all parliament implementations.
 *
 * Each parliament (Sweden, EU, Bundestag, ...) implements this. Routes are
 * written against this interface and stay parliament-agnostic. Parliament-
 * specific operations (AI summaries for Sweden, MEP admin tools for EU, etc.)
 * live in the concrete classes and are wired separately.
 */
public interface Parliament {

    // -------------------------------------------------------------------------
    // Listings
    // -------------------------------------------------------------------------

    /** Sorted, paginated list of proposals for the upcoming/finished pages. */
    JSONArray getSortedProposals(String sortOption, boolean upcoming, int offset, String searchTerm);

    // -------------------------------------------------------------------------
    // Home page highlights
    // -------------------------------------------------------------------------

    /** Up to 3 upcoming proposals to feature on the home page. */
    List<JSONObject> getHighlightedUpcoming();

    /** Up to 3 finished proposals to feature on the home page. */
    List<JSONObject> getHighlightedFinished();

    // -------------------------------------------------------------------------
    // Page model building
    // Returns a Map<String,Object> ready to pass to FreeMarker. Routes add
    // the common loggedIn/profile attributes on top.
    // -------------------------------------------------------------------------

    /** True if this proposal id is still upcoming (not yet voted on). */
    boolean isUpcoming(String proposalId);

    /** Model for the vote page (proposal not yet decided). */
    Map<String, Object> buildVotePageModel(String proposalId, String userId);

    /** Model for the result page (proposal already decided). */
    Map<String, Object> buildResultPageModel(String proposalId, String userId);

    // -------------------------------------------------------------------------
    // User voting
    // -------------------------------------------------------------------------

    boolean alreadyVoted(String proposalId, String userId);

    /**
     * Cast a vote. Returns a human-readable message (success or error reason).
     * region is a country code (EU) or Swedish region code (Riksdagen).
     */
    String vote(String proposalId, String userId, boolean agreed,
                String gender, Integer birthYear, String region, boolean verified);

    /** Aggregate user votes on this site: {votesFor, votesAgainst}. */
    JSONObject getUserVoteCounts(String proposalId);

    /** User votes filtered by demographic categories. Returns [votesFor, votesAgainst]. */
    List<Integer> getCategoryVotes(String proposalId, JSONObject categories);

    // -------------------------------------------------------------------------
    // Parliament vote data
    // -------------------------------------------------------------------------

    /**
     * The parliament's own vote counts: {votesFor, votesAgainst, votesAbstain, votesAbsent}.
     * For Riksdagen the id is "betankId:punkt"; for EU it is a voteId.
     */
    JSONObject getParliamentVoteCounts(String proposalId);

    /**
     * Per-member votes. For Riksdagen returns ledamot data; for EU returns MEP data.
     * The JSON structure is parliament-specific and consumed by the frontend JS.
     */
    JSONObject getMemberVotes(String proposalId);

    // -------------------------------------------------------------------------
    // Highlights management (admin)
    // -------------------------------------------------------------------------

    /** All highlighted proposal ids with title/date, for the admin highlights page. */
    List<JSONObject> getAllHighlightDetails();

    void addHighlight(String proposalId);

    void removeHighlight(String proposalId);

    // -------------------------------------------------------------------------
    // Config
    // -------------------------------------------------------------------------

    ParliamentConfig getConfig();
}
