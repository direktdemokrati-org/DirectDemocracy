package com.direkt_company.app.routes;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONObject;
import org.pac4j.core.config.Config;
import org.pac4j.sparkjava.SecurityFilter;

import com.direkt_company.app.App;
import com.direkt_company.app.parliament.Parliament;
import com.direkt_company.app.parliament.ParliamentConfig;
import com.direkt_company.app.query.BetankandeQuery;

import freemarker.template.Configuration;
import freemarker.template.Version;
import spark.ModelAndView;
import static spark.Spark.before;
import static spark.Spark.get;
import static spark.Spark.halt;
import spark.template.freemarker.FreeMarkerEngine;

public class PageRoutes {

    public static void registerRoutes(Parliament parliament, Config authConfig, boolean production) {
        ParliamentConfig cfg = parliament.getConfig();

        Configuration fmConfig = new Configuration(new Version("2.3.34"));
        fmConfig.setClassForTemplateLoading(App.class, "/templates");
        fmConfig.setDefaultEncoding("utf8");
        FreeMarkerEngine fm = new FreeMarkerEngine(fmConfig);

        String voteTpl   = "pages/" + cfg.name + "/vote.ftl";
        String resultTpl = "pages/" + cfg.name + "/result.ftl";

        SecurityFilter adminFilter = new SecurityFilter(authConfig, "OidcClient", "isAdmin");
        SecurityFilter authFilter  = new SecurityFilter(authConfig, "OidcClient", "isAuthenticated");

        // Auth guards
        before(cfg.votePath.replace(":id", ":id") + "/admin", adminFilter);
        before(cfg.resultPath.replace(":id", ":id") + "/admin", adminFilter);
        before("/admin", adminFilter);
        before("/highlights", adminFilter);
        before("/profil", authFilter);

        // ------------------------------------------------------------------ //
        //  Common pages
        // ------------------------------------------------------------------ //

        get("/", "text/html", (req, res) -> {
            Map<String, Object> model = baseModel(req, cfg);
            model.put("upcomingHighlights", parliament.getHighlightedUpcoming());
            model.put("finishedHighlights", parliament.getHighlightedFinished());
            return new ModelAndView(model, "pages/home.ftl");
        }, fm);

        get("/admin", "text/html", (req, res) ->
            new ModelAndView(baseModel(req, cfg), "pages/admin.ftl"), fm);

        get("/highlights", "text/html", (req, res) -> {
            Map<String, Object> model = baseModel(req, cfg);
            model.put("highlights", parliament.getAllHighlightDetails());
            return new ModelAndView(model, "pages/highlights.ftl");
        }, fm);

        get("/terms", "text/html", (req, res) ->
            new ModelAndView(baseModel(req, cfg), "pages/terms.ftl"), fm);

        get("/contact", "text/html", (req, res) ->
            new ModelAndView(baseModel(req, cfg), "pages/contact.ftl"), fm);

        get("/profil", "text/html", (req, res) -> {
            Map<String, Object> model = baseModel(req, cfg);
            model.put("verified", req.attribute("verified"));
            return new ModelAndView(model, "pages/profile.ftl");
        }, fm);

        // ------------------------------------------------------------------ //
        //  Parliament-specific listing pages (URL from config)
        // ------------------------------------------------------------------ //

        get(cfg.upcomingPath, "text/html", (req, res) ->
            new ModelAndView(baseModel(req, cfg), "pages/upcoming.ftl"), fm);

        get(cfg.finishedPath, "text/html", (req, res) ->
            new ModelAndView(baseModel(req, cfg), "pages/finished.ftl"), fm);

        // ------------------------------------------------------------------ //
        //  Vote page  (cfg.votePath = "/votering/:id" or "/vote/:id")
        // ------------------------------------------------------------------ //

        get(cfg.votePath, "text/html", (req, res) -> {
            String id = req.params("id");
            if(!BetankandeQuery.betankandeExist(id)) {
                throw halt(404);
            }
            if (!parliament.isUpcoming(id)) {
                res.redirect(cfg.resultUrl(id));
                throw halt();
            }
            Map<String, Object> model = baseModel(req, cfg);
            model.putAll(parliament.buildVotePageModel(id, req.attribute("userId")));
            return new ModelAndView(model, voteTpl);
        }, fm);

        get(cfg.votePath + "/admin", "text/html", (req, res) -> {
            String id = req.params("id");
            if (!parliament.isUpcoming(id)) throw halt(404);
            Map<String, Object> model = baseModel(req, cfg);
            model.putAll(parliament.buildVotePageModel(id, req.attribute("userId")));
            model.put("admin", true);
            return new ModelAndView(model, voteTpl);
        }, fm);

        // ------------------------------------------------------------------ //
        //  Result page  (cfg.resultPath = "/resultat/:id" or "/result/:id")
        // ------------------------------------------------------------------ //

        get(cfg.resultPath, "text/html", (req, res) -> {
            String id = req.params("id");
            if(!BetankandeQuery.betankandeExist(id)) {
                throw halt(404);
            }
            if (parliament.isUpcoming(id)) {
                res.redirect(cfg.voteUrl(id));
                throw halt();
            }
            Map<String, Object> model = baseModel(req, cfg);
            model.putAll(parliament.buildResultPageModel(id, req.attribute("userId")));
            return new ModelAndView(model, resultTpl);
        }, fm);

        get(cfg.resultPath + "/admin", "text/html", (req, res) -> {
            String id = req.params("id");
            if (parliament.isUpcoming(id)) throw halt(404);
            Map<String, Object> model = baseModel(req, cfg);
            model.putAll(parliament.buildResultPageModel(id, req.attribute("userId")));
            model.put("admin", true);
            return new ModelAndView(model, resultTpl);
        }, fm);

        // ------------------------------------------------------------------ //
        //  Sweden-specific pages
        // ------------------------------------------------------------------ //

        String personalDataTpl = "eu".equals(cfg.name) ? "pages/eu/personal-data.ftl" : "pages/personal-data.ftl";
        get("/personuppgifter", "text/html", (req, res) ->
            new ModelAndView(baseModel(req, cfg), personalDataTpl), fm);

        if ("sweden".equals(cfg.name)) {
            get("/dokument", "text/html", (req, res) ->
                new ModelAndView(baseModel(req, cfg), "pages/dokument.ftl"), fm);
        }
    }

    /** Common model attributes added to every page. */
    private static Map<String, Object> baseModel(spark.Request req, ParliamentConfig cfg) {
        Map<String, Object> model = new HashMap<>();
        model.put("loggedIn", req.attribute("loggedIn"));
        model.put("profile", req.attribute("profile"));
        model.put("parliament", cfg.name);
        model.put("upcomingPath", cfg.upcomingPath);
        model.put("finishedPath", cfg.finishedPath);
        model.put("votePathPrefix", cfg.votePath.replace("/:id", "/"));
        model.put("resultPathPrefix", cfg.resultPath.replace("/:id", "/"));
        model.put("i18n", buildI18n(cfg.name));
        return model;
    }

    /**
     * Loads translations from i18n.json and returns a flat map for the given parliament.
     * Each key in the JSON has the shape: "key": { "sweden": "...", "eu": "..." }
     */
    private static Map<String, String> buildI18n(String parliament) {
        try (InputStream is = PageRoutes.class.getResourceAsStream("/i18n.json")) {
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            JSONObject all = new JSONObject(json);
            Map<String, String> m = new HashMap<>();
            for (String key : all.keySet()) {
                JSONObject entry = all.getJSONObject(key);
                if (entry.has(parliament)) {
                    m.put(key, entry.getString(parliament));
                }
            }
            return m;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load i18n.json", e);
        }
    }
}
