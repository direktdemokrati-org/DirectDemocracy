package com.direkt_company.app.query;

import java.util.List;

import com.direkt_company.app.model.base.Proposal;

import io.ebean.DB;

/**
 * Shared queries for the Proposal (base table) model.
 * Used by all parliament implementations that store vote data in the Proposal table.
 */
public class ProposalQuery {

    /**
     * Fetches all proposals, optionally filtered by title.
     * Returns non-moved proposals only when filtering is needed by callers.
     */
    public static List<Proposal> findAll(String titleFilter) {
        var q = DB.find(Proposal.class);
        if (titleFilter != null && !titleFilter.isBlank()) {
            q.where().icontains("title", titleFilter);
        }
        return q.findList();
    }

    /**
     * Fetches all proposals belonging to the given group (betankandeId).
     */
    public static List<Proposal> getByGroup(String groupId) {
        return DB.find(Proposal.class)
                .where()
                .eq("betankandeId", groupId)
                .findList();
    }

    /**
     * Searches upcoming proposals (outcome=null, not moved) by title.
     */
    public static List<Proposal> searchUpcoming(String titleQuery, int maxRows) {
        return DB.find(Proposal.class)
                .where()
                .isNull("outcome")
                .eq("moved", false)
                .icontains("title", titleQuery)
                .orderBy("created_at asc")
                .setMaxRows(maxRows)
                .findList();
    }

    public static boolean hasMethod(String id) {
        Proposal p = DB.find(Proposal.class).where().eq("betankande_id", id).findOne();
        return p.getMethod() != null;
    }
}
