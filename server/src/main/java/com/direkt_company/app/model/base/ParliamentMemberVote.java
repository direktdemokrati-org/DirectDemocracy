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
 * How a parliament member voted on a proposal.
 * Sweden: riksdagsledamot vote on a forslag (proposal_id = betankandeId:punkt).
 * EU:     MEP vote on an EP resolution (proposal_id = voteId).
 */
@Entity
@Table(name = "parliament_member_vote",
       uniqueConstraints = @UniqueConstraint(columnNames = {"proposal_id", "member_id"}))
public class ParliamentMemberVote extends Model {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(length = 64, name = "proposal_id", nullable = false)
    String proposalId;

    @Column(length = 64, name = "member_id", nullable = false)
    String memberId;

    /** Normalised vote type: "yes", "no", "abstain", "absent". */
    @Column(length = 20, name = "vote_type", nullable = false)
    String voteType;

    public Long   getId()         { return id; }
    public String getProposalId() { return proposalId; }
    public String getMemberId()   { return memberId; }
    public String getVoteType()   { return voteType; }
}
