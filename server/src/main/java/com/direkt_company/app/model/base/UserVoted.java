package com.direkt_company.app.model.base;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Tracks which proposals a user has already voted on (dedup check).
 */
@Entity
@Table(name = "user_voted")
public class UserVoted extends Model {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(length = 64, name = "proposal_id")
    String proposalId;

    @Column(length = 128, name = "user_id", nullable = false)
    String userId;

    public Long   getId()         { return id; }
    public String getProposalId() { return proposalId; }
    public String getUserId()     { return userId; }

    public void setProposalId(String v) { this.proposalId = v; }
    public void setUserId(String v)     { this.userId = v; }
}
