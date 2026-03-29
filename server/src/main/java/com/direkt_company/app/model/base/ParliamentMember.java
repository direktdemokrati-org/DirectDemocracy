package com.direkt_company.app.model.base;

import io.ebean.Model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A member of parliament.
 * Sweden: riksdagsledamot (id = intressentId).
 * EU:     MEP (id = mepId).
 */
@Entity
@Table(name = "parliament_member")
public class ParliamentMember extends Model {

    @Id
    @Column(length = 64, nullable = false)
    String id;

    @Column(length = 200, nullable = false)
    String name;

    /** Sweden: party name.  EU: country political group abbreviation. */
    @Column(length = 100)
    String party;

    /** EU: EP political group name.  Sweden: null. */
    @Column(length = 200, name = "group_name")
    String groupName;

    /** EU: member country.  Sweden: valkrets (electoral district). */
    @Column(length = 100)
    String country;

    /** Sweden: kon.  EU: gender. */
    @Column(length = 8)
    String gender;

    /** Sweden: fodd.  EU: parsed birth year. */
    @Column(name = "birth_year")
    Integer birthYear;

    @Column(length = 200, name = "profile_pic_url")
    String profilePicUrl;

    /** Parliament-specific extra fields (e.g. EU group abbreviations). */
    @Column(columnDefinition = "JSON")
    String extra;

    public String  getId()           { return id; }
    public String  getName()         { return name; }
    public String  getParty()        { return party; }
    public String  getGroupName()    { return groupName; }
    public String  getCountry()      { return country; }
    public String  getGender()       { return gender; }
    public Integer getBirthYear()    { return birthYear; }
    public String  getProfilePicUrl(){ return profilePicUrl; }
    public String  getExtra()        { return extra; }
}
