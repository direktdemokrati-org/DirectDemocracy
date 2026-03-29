package com.direkt_company.app.model.base;

import java.time.Instant;

import io.ebean.Model;
import io.ebean.annotation.WhenCreated;
import io.ebean.annotation.WhenModified;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "aisummary")
public class AISummary extends Model {

    @Id
    @Column(length = 64, name = "betankande_id", nullable = false)
    String betankandeId;

    @Column(columnDefinition = "TEXT")
    String summary;

    @Column(length = 50)
    String model;

    @Column(columnDefinition = "TEXT")
    String prompt;

    @Column(columnDefinition = "TEXT")
    String stats;

    @Column(name = "token_stats", columnDefinition = "TEXT")
    String tokenStats;

    @Column(name = "created_at")
    @WhenCreated
    Instant createdAt;

    @Column(name = "updated_at")
    @WhenModified
    Instant updatedAt;

    public String  getBetankandeId() { return betankandeId; }
    public String  getSummary()      { return summary; }
    public String  getModel()        { return model; }
    public String  getPrompt()       { return prompt; }
    public String  getStats()        { return stats; }
    public String  getTokenStats()   { return tokenStats; }
    public Instant getCreatedAt()    { return createdAt; }
    public Instant getUpdatedAt()    { return updatedAt; }
}
