package com.direkt_company.app.model.base;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Aggregated citizen vote counts per proposal.
 * Used for fast reads on vote result pages.
 */
@Entity
@Table(name = "user_votes")
public class UserVotes extends Model {

    @Id
    @Column(length = 64, name = "proposal_id", nullable = false)
    String proposalId;

    @Column(name = "votes_for")
    Integer votesFor;

    @Column(name = "votes_against")
    Integer votesAgainst;

    public String  getProposalId()   { return proposalId; }
    public Integer getVotesFor()     { return votesFor; }
    public Integer getVotesAgainst() { return votesAgainst; }

    public void setProposalId(String v)    { this.proposalId = v; }
    public void setVotesFor(Integer v)     { this.votesFor = v; }
    public void setVotesAgainst(Integer v) { this.votesAgainst = v; }
}
