package com.direkt_company.app.model.sweden;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "proposition")
public class Proposition extends Model {

    @Id
    @Column(length = 15, nullable = true, name = "prop_id", unique = true)
    String propId;

    @Column(length = 2000, nullable = true, name = "title")
    String title;

    @Column(length = 15, nullable = true, name = "prop_human_id")
    String propHumanId;

    @Column(nullable = true, name = "publicerad")
    java.time.LocalDate publicerad;

    @Column(length = 200, nullable = true, name = "organ")
    String organ;

    @Column(nullable = true, name = "num_yrkanden")
    Integer numYrkanden;

    public String           getPropId()      { return propId; }
    public String           getTitle()       { return title; }
    public String           getPropHumanId() { return propHumanId; }
    public java.time.LocalDate getPublicerad() { return publicerad; }
    public String           getOrgan()       { return organ; }
    public Integer          getNumYrkanden() { return numYrkanden; }
}
