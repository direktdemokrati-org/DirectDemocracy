package com.direkt_company.app.model.base;

import java.time.Instant;

import io.ebean.Model;
import io.ebean.annotation.DbDefault;
import io.ebean.annotation.WhenCreated;
import io.ebean.annotation.WhenModified;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * An individual voteable item.
 * Sweden: one forslag/punkt (voteId = betankandeId + ":" + punkt, e.g. "hc01nu20:0").
 * EU:     one EP resolution (voteId = e.g. "MTG-PL-2026-01-22-DEC-183021").
 */
@Entity
@Table(name = "proposal")
public class Proposal extends Model {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    /** Parliament-specific business key. Unique per parliament. */
    @Column(length = 64, name = "vote_id", nullable = false, unique = true)
    String voteId;

    @Column(length = 64, name = "betankande_id")
    String betankandeId;

    @Column(columnDefinition = "TEXT")
    String title;

    /** Sweden: forslag index (0-based).  EU: null. */
    @Column
    Integer punkt;

    /** EU: link to EP document.  Sweden: null. */
    @Column(length = 2048, name = "doc_url")
    String docUrl;

    /** How the parliament itself voted. */
    @Column(name = "votes_for")     Integer votesFor;
    @Column(name = "votes_against") Integer votesAgainst;
    @Column(name = "votes_abstain") Integer votesAbstain;
    @Column(name = "votes_absent")  Integer votesAbsent;

    /** EU: ADOPTED / REJECTED / LAPSED.  Sweden: null. */
    @Column(length = 20)
    String outcome;

    /** EU: vote method (e.g. RCV, SHOW_OF_HANDS).  Sweden: null. */
    @Column(length = 64)
    String method;

    /** EU: activity date. Sweden: betankande date. */
    @Column
    java.time.LocalDate date;

    /**
     * EU: links this finished proposal back to the vote_id it replaced.
     * Set by the admin link-upcoming tool.
     */
    @Column(length = 64, name = "upcoming_vote_id")
    String upcomingVoteId;

    /**
     * EU: true when this proposal was superseded by a finished group and
     * should be hidden from the upcoming list.
     */
    @Column(name = "moved", columnDefinition = "BOOLEAN DEFAULT FALSE")
    boolean moved;

    /** Parliament-specific extra fields stored as JSON. */
    @Column(columnDefinition = "JSON")
    String extra;

    @Column(name = "created_at", nullable = false)
    @WhenCreated
    @DbDefault("'1970-01-01 00:00:00'")
    Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    @WhenModified
    @DbDefault("'1970-01-01 00:00:00'")
    Instant updatedAt;

    public Long   getId()            { return id; }
    public String getVoteId()        { return voteId; }
    public String getBetankandeId()  { return betankandeId; }
    public String getTitle()         { return title; }
    public Integer getPunkt()        { return punkt; }
    public String getDocUrl()        { return docUrl; }
    public Integer getVotesFor()     { return votesFor; }
    public Integer getVotesAgainst() { return votesAgainst; }
    public Integer getVotesAbstain() { return votesAbstain; }
    public Integer getVotesAbsent()  { return votesAbsent; }
    public String  getOutcome()          { return outcome; }
    public String  getMethod()           { return method; }
    public java.time.LocalDate getDate() { return date; }
    public String  getUpcomingVoteId()   { return upcomingVoteId; }
    public boolean isMoved()             { return moved; }
    public String  getExtra()            { return extra; }

    public void setVoteId(String v)          { this.voteId = v; }
    public void setUpcomingVoteId(String v)  { this.upcomingVoteId = v; }
    public void setMoved(boolean v)          { this.moved = v; }
    public Instant getCreatedAt()    { return createdAt; }
    public Instant getUpdatedAt()    { return updatedAt; }
}
