package com.direkt_company.app.model.sweden;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "dok_forslag", indexes = {
    @Index(name = "idx_dok_forslag_betank_id", columnList = "betank_id"),
    @Index(name = "idx_dok_forslag_dok_id", columnList = "dok_id"),
    @Index(name = "idx_dok_forslag_passed", columnList = "passed")
})
public class DokForslag extends Model {
    @Id
    @Column(name = "id")
    Long id;

    @Column(length = 15, nullable = false, name = "betank_id")
    String betankId;

    @Column(nullable = false, name = "forslag_number")
    Integer forslagNumber;

    @Column(length = 15, nullable = true, name = "dok_id")
    String dokId;

    @Column(length = 20, nullable = false, name = "dok_type")
    String dokType;

    @Column(length = 20, nullable = false, name = "dok_human_id")
    String dokHumanId;

    @Column(length = 100, nullable = true, name = "yrkande")
    String yrkande;

    @Column(nullable = true, name = "passed")
    Boolean passed;

    public Long    getId()            { return id; }
    public String  getBetankId()      { return betankId; }
    public Integer getForslagNumber() { return forslagNumber; }
    public String  getDokId()         { return dokId; }
    public String  getDokType()       { return dokType; }
    public String  getDokHumanId()    { return dokHumanId; }
    public String  getYrkande()       { return yrkande; }
    public Boolean getPassed()        { return passed; }
}
