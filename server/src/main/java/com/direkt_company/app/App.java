package com.direkt_company.app;

import java.io.IOException;
import java.nio.file.Paths;
import java.sql.SQLException;

import org.pac4j.core.config.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.direkt_company.app.auth.OidcAuthConfigFactory;
import com.direkt_company.app.chronjobs.AiSummaryJob;
import com.direkt_company.app.chronjobs.DownloadJob;
import com.direkt_company.app.parliament.Parliament;
import com.direkt_company.app.parliament.ParliamentFactory;
import com.direkt_company.app.query.sweden.SwedenProposalQuery;
import com.direkt_company.app.routes.ApiRoutes;
import com.direkt_company.app.routes.AuthRoutes;
import com.direkt_company.app.routes.PageRoutes;

import io.ebean.migration.MigrationConfig;
import io.ebean.migration.MigrationRunner;
import io.github.cdimascio.dotenv.Dotenv;
import spark.Spark;
import static spark.Spark.port;
import static spark.Spark.staticFileLocation;

public class App {
    private static final Logger log = LoggerFactory.getLogger(App.class);

    static DbHandler db;
    static SwedenProposalQuery swedenQuery;
    public static Parliament parliament;

    static Dotenv dotenv = Dotenv.configure().directory(Paths.get("..", ".env").toString()).load();

    public static void main(String[] args) throws IOException {
        boolean production = Boolean.parseBoolean(dotenv.get("PRODUCTION"));
        boolean generateAiSummaries = Boolean.parseBoolean(dotenv.get("GENERATE_AI_SUMMARIES", "false"));
        String parliamentName = dotenv.get("PARLIAMENT");
        if (parliamentName == null || parliamentName.isBlank()) {
            throw new IllegalStateException("PARLIAMENT environment variable must be set (e.g. 'sweden' or 'eu')");
        }

        staticFileLocation("/public");

        String dbName = dotenv.get("DB_NAME");
        String user = dotenv.get("DB_USER");
        String pass = dotenv.get("DB_PASSWORD");

        try {
            db = new DbHandler(dbName, dotenv.get("DB_HOST"), dotenv.get("DB_PORT"), user, pass);
        } catch (SQLException e) {
            log.error("Failed to connect to database", e);
            return;
        }

        // Expose to Ebean's YAML resolver so ${PARLIAMENT} in application.yml resolves
        System.setProperty("PARLIAMENT", parliamentName);

        MigrationConfig mc = new MigrationConfig();
        log.info("Starting parliament={} db={}", parliamentName, dbName);
        log.info("AI summary generation enabled={}", generateAiSummaries);
        String migrationPath = "dbmigration/" + parliamentName;
        mc.setMigrationPath(migrationPath);
        mc.setPlatform("mysql");
        mc.setDbUrl(db.getUrl());
        mc.setDbUsername(user);
        mc.setDbPassword(pass);
        new MigrationRunner(mc).run();

        swedenQuery = new SwedenProposalQuery(db.getDataSource());

        parliament = ParliamentFactory.create(parliamentName, db, swedenQuery);

        new Thread(new DownloadJob()).start();
        if (generateAiSummaries) {
            new Thread(new AiSummaryJob()).start();
        }

        if (production) {
            String keystoreFilePath = Paths.get("..", "keystore-" + parliamentName + ".jks").toString();
            Spark.secure(keystoreFilePath, "password", null, null);
        }

        port(Integer.parseInt(dotenv.get("APP_PORT", "80")));

        OidcAuthConfigFactory authConfigFactory = new OidcAuthConfigFactory(
            dotenv.get("OIDC_WELL_KNOWN"),
            dotenv.get("OIDC_CLIENT_ID"),
            dotenv.get("OIDC_CLIENT_SECRET"),
            dotenv.get("APP_HOME") + "/login-callback",
            dotenv.get("ADMIN_ROLE")
        );
        final Config authConfig = authConfigFactory.build();

        AuthRoutes.registerRoutes(db, authConfig, dotenv.get("APP_HOME"));
        PageRoutes.registerRoutes(parliament, authConfig, production);
        ApiRoutes.registerRoutes(parliament, authConfig, production, generateAiSummaries);
    }
}
