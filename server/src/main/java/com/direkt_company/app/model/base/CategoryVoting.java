package com.direkt_company.app.model.base;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Cached citizen vote counts per demographic slice of a proposal.
 * Allows fast "how did [women aged 30-40 in Stockholm] vote?" queries.
 */
@Entity
@Table(name = "category_voting",
       uniqueConstraints = @UniqueConstraint(columnNames = {"proposal_id", "kon", "location", "age_bucket", "verified"}))
public class CategoryVoting extends Model {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(length = 64, name = "proposal_id", nullable = false)
    String proposalId;

    @Column(name = "votes_for", nullable = false)
    int votesFor;

    @Column(name = "votes_against", nullable = false)
    int votesAgainst;

    /** Gender filter value (e.g. "Man", "Kvinna"). */
    @Column(length = 8)
    String kon;

    /** Region/country code. */
    @Column(length = 100)
    String location;

    @Column(name = "age_bucket")
    Integer ageBucket;

    @Column(name = "verified", columnDefinition = "BOOLEAN NOT NULL DEFAULT TRUE")
    boolean verified;

    public Long    getId()           { return id; }
    public String  getProposalId()   { return proposalId; }
    public int     getVotesFor()     { return votesFor; }
    public int     getVotesAgainst() { return votesAgainst; }
    public String  getKon()          { return kon; }
    public String  getLocation()     { return location; }
    public Integer getAgeBucket()    { return ageBucket; }
    public boolean isVerified()      { return verified; }

    public void setProposalId(String v)  { this.proposalId = v; }
    public void setVotesFor(int v)       { this.votesFor = v; }
    public void setVotesAgainst(int v)   { this.votesAgainst = v; }
    public void setKon(String v)         { this.kon = v; }
    public void setLocation(String v)    { this.location = v; }
    public void setAgeBucket(Integer v)  { this.ageBucket = v; }
    public void setVerified(boolean v)   { this.verified = v; }
}
