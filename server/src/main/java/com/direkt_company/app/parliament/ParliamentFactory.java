package com.direkt_company.app.parliament;

import com.direkt_company.app.DbHandler;
import com.direkt_company.app.parliament.eu.EuParliament;
import com.direkt_company.app.parliament.sweden.SwedenParliament;
import com.direkt_company.app.query.sweden.SwedenProposalQuery;

/**
 * Creates the Parliament implementation for this deployment based on the
 * PARLIAMENT environment variable ("sweden" or "eu").
 *
 * Adding a new parliament: implement Parliament, add a case here.
 */
public class ParliamentFactory {

    public static Parliament create(String parliamentName, DbHandler db, SwedenProposalQuery swedenQuery) {
        return switch (parliamentName.toLowerCase()) {
            case "eu"      -> new EuParliament(db);
            case "sweden"  -> new SwedenParliament(db, swedenQuery);
            default        -> throw new IllegalArgumentException("Unknown parliament: " + parliamentName);
        };
    }
}
