package com.direkt_company.app.model.sweden;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "motion", indexes = {
    @Index(name = "idx_motion_author_name", columnList = "author_name"),
    @Index(name = "idx_motion_author_party", columnList = "author_party"),
    @Index(name = "idx_motion_publicerad", columnList = "publicerad")
})
public class Motion extends Model {

    @Id
    @Column(length = 15, nullable = true, name = "motion_id", unique = true)
    String motionId;

    @Column(length = 2000, nullable = true, name = "title")
    String title;

    @Column(length = 15, nullable = true, name = "motion_human_id")
    String motionHumanId;

    @Column(length = 200, nullable = true, name = "author")
    String author;

    @Column(length = 150, nullable = true, name = "author_name")
    String authorName;

    @Column(length = 40, nullable = true, name = "author_party")
    String authorParty;

    @Column(nullable = true, name = "publicerad")
    java.time.LocalDate publicerad;

    @Column(length = 20, nullable = true, name = "organ")
    String organ;

    @Column(nullable = true, name = "num_yrkanden")
    Integer numYrkanden;

    public String           getMotionId()      { return motionId; }
    public String           getTitle()         { return title; }
    public String           getMotionHumanId() { return motionHumanId; }
    public String           getAuthor()        { return author; }
    public String           getAuthorName()    { return authorName; }
    public String           getAuthorParty()   { return authorParty; }
    public java.time.LocalDate getPublicerad() { return publicerad; }
    public String           getOrgan()         { return organ; }
    public Integer          getNumYrkanden()   { return numYrkanden; }
}
