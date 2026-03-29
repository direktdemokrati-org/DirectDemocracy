package com.direkt_company.app.model.base;

import java.sql.Date;
import java.time.Instant;

import io.ebean.Model;
import io.ebean.annotation.DbDefault;
import io.ebean.annotation.WhenCreated;
import io.ebean.annotation.WhenModified;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * A group of proposals being considered together.
 * Sweden: one betankande contains N forslag (proposals).
 * EU:     one betankande wraps a single EP resolution (groupId).
 */
@Entity
@Table(name = "betankande")
public class Betankande extends Model {

    @Column(length = 64, nullable = false, unique = true)
    String id;

    @Column(length = 2000)
    String title;

    @Column
    Date date;

    @Column
    boolean upcoming;

    /** Sweden: betankande human-readable id.  EU: meetingId or similar. */
    @Column(length = 64, name = "human_id")
    String humanId;

    /** Cached total citizen vote count (updated by voting logic). */
    @Column(name = "votes", columnDefinition = "INT DEFAULT 0")
    int votes;

    /** Cached count of proposals in this betankande (updated by data import). */
    @Column(name = "forslag_length", columnDefinition = "INT DEFAULT 0")
    int forslagLength;

    /** True when an admin has pinned this to the home page. */
    @Column(name = "highlighted", columnDefinition = "BOOLEAN DEFAULT FALSE")
    boolean highlighted;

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

    public String getId()        { return id; }
    public String getTitle()     { return title; }
    public Date   getDate()      { return date; }
    public boolean isUpcoming()  { return upcoming; }
    public String getHumanId()   { return humanId; }
    public int getVotes()                 { return votes; }
    public int getForslagLength()         { return forslagLength; }
    public boolean isHighlighted()        { return highlighted; }
    public void setHighlighted(boolean v) { this.highlighted = v; }
    public String getExtra()     { return extra; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
