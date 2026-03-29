package com.direkt_company.app.query;

import java.util.List;

import com.direkt_company.app.model.base.Betankande;

import io.ebean.DB;

/**
 * Shared queries for the Betankande (proposal group) table.
 * Used by all parliament implementations.
 */
public class BetankandeQuery {

    public static List<String> getAllHighlightIds() {
        return DB.find(Betankande.class)
                .select("id")
                .where()
                .eq("highlighted", true)
                .findSingleAttributeList();
    }

    public static List<Betankande> getHighlightedUpcoming(int maxRows) {
        List<Betankande> highlighted = DB.find(Betankande.class)
                .where()
                .eq("upcoming", true)
                .eq("highlighted", true)
                .orderBy("date asc")
                .setMaxRows(maxRows)
                .findList();

        if (highlighted.isEmpty()) {
            highlighted = DB.find(Betankande.class)
                    .where()
                    .eq("upcoming", true)
                    .orderBy("date asc")
                    .setMaxRows(1)
                    .findList();
        }
        return highlighted;
    }

    public static List<Betankande> getHighlightedFinished(int maxRows) {
        List<Betankande> highlighted = DB.find(Betankande.class)
                .where()
                .eq("upcoming", false)
                .eq("highlighted", true)
                .orderBy("date desc")
                .setMaxRows(maxRows)
                .findList();

        if (highlighted.isEmpty()) {
            highlighted = DB.find(Betankande.class)
                    .where()
                    .eq("upcoming", false)
                    .orderBy("date desc")
                    .setMaxRows(1)
                    .findList();
        }
        return highlighted;
    }

    public static void setHighlighted(String id, boolean highlighted) {
        Betankande b = DB.find(Betankande.class).where().eq("id", id).findOne();
        if (b != null) {
            b.setHighlighted(highlighted);
            DB.update(b);
        }
    }

    public static boolean isUpcoming(String id) {
        Betankande b = DB.find(Betankande.class).where().eq("id", id).findOne();
        return b.isUpcoming();
    }

    public static boolean betankandeExist(String id) {
        Betankande b = DB.find(Betankande.class).where().eq("id", id).findOne();
        return b != null;
    }
}
