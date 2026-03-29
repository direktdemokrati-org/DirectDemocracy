package com.direkt_company.app.integration;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestInstance;

import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Base class for integration tests that need a real database.
 *
 * Before any test in a subclass runs:
 *   1. The .env file is loaded (from one directory above server/).
 *   2. A raw JDBC connection is established.
 *   3. Synthetic test rows are inserted via DatabaseSeeder.
 *
 * After all tests in the subclass finish, the test rows are deleted.
 *
 * If the database is unavailable the entire test class is silently skipped
 * (JUnit Assumption), so CI without a DB still passes.
 *
 * To run only these tests:
 *   ./scripts/run-tests.sh db-integration
 */
@Tag("db-integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class IntegrationTestBase {

    protected Connection conn;

    @BeforeAll
    void setUpDatabase() throws Exception {
        Dotenv env;
        try {
            env = Dotenv.configure()
                    .directory(Paths.get("..", ".env").toString())
                    .load();
        } catch (DotenvException e) {
            assumeTrue(false, "Skipping DB integration tests: .env file not found (" + e.getMessage() + ")");
            return;
        }

        String dbName  = env.get("DB_NAME");
        String host    = env.get("DB_HOST");
        String port    = env.get("DB_PORT", "3306");
        String user    = env.get("DB_USER");
        String pass    = env.get("DB_PASSWORD");

        // Expose as system properties so Ebean's application.yml can resolve ${DB_*} and ${PARLIAMENT}
        String parliament = env.get("PARLIAMENT", "sweden");
        System.setProperty("PARLIAMENT",    parliament);
        System.setProperty("DB_NAME",       dbName);
        System.setProperty("DB_HOST",       host);
        System.setProperty("DB_PORT",       port);
        System.setProperty("DB_USER",       user);
        System.setProperty("DB_PASSWORD",   pass);

        String url = String.format("jdbc:mysql://%s:%s/%s", host, port, dbName);
        try {
            conn = DriverManager.getConnection(url, user, pass);
        } catch (SQLException e) {
            assumeTrue(false, "Skipping DB integration tests: cannot connect to database (" + e.getMessage() + ")");
            return;
        }

        DatabaseSeeder.seed(conn);
    }

    @AfterAll
    void tearDownDatabase() throws SQLException {
        if (conn != null && !conn.isClosed()) {
            DatabaseSeeder.cleanup(conn);
            conn.close();
        }
    }
}
