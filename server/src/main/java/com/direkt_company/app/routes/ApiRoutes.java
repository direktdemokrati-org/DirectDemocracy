package com.direkt_company.app.routes;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;
import org.pac4j.core.config.Config;
import org.pac4j.core.profile.Gender;
import org.pac4j.core.profile.UserProfile;
import org.pac4j.sparkjava.SecurityFilter;

import com.direkt_company.app.Statistics;
import com.direkt_company.app.parliament.Parliament;
import com.direkt_company.app.parliament.sweden.SwedenParliament;
import com.direkt_company.app.query.eu.EuProposalQuery;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.github.cdimascio.dotenv.Dotenv;
import static spark.Spark.before;
import static spark.Spark.get;
import static spark.Spark.post;

public class ApiRoutes {
    private static final Logger log = LoggerFactory.getLogger(ApiRoutes.class);

    static Dotenv dotenv = Dotenv.configure().directory(Paths.get("..", ".env").toString()).load();

    public static void registerRoutes(Parliament parliament, Config authConfig, boolean production, boolean generateAiSummaries) {

        SecurityFilter authenticatedFilter = new SecurityFilter(authConfig, "OidcClient", "isAuthenticated");
        SecurityFilter adminFilter = new SecurityFilter(authConfig, "OidcClient", "isAdmin");

        before("/api/remove-all-information", authenticatedFilter);

        before("/api/generate_ai_summary", adminFilter);

        if (production) {
            before("/api/add-highlight/:id", adminFilter);
            before("/api/remove-highlight/:id", adminFilter);
            before("/api/admin/*", adminFilter);
        }

        // ------------------------------------------------------------------ //
        //  Common API endpoints (parliament-agnostic)
        // ------------------------------------------------------------------ //

        post("/api/decisions", (req, res) -> {
            JSONObject json = new JSONObject(req.body());
            int num = json.getInt("num");
            String searchTerm = json.getString("search_term");
            String sortOption = json.getString("sorting_option");
            boolean finishedBeslut = json.getBoolean("finished");
            return parliament.getSortedProposals(sortOption, !finishedBeslut, num, searchTerm);
        });

        post("/api/vote/:id", (req, res) -> {
            JSONObject json = new JSONObject(req.body());
            JSONObject responseData = new JSONObject();
            String vote = json.getString("vote");
            String beslut_id = req.params("id");
            if (!req.attribute("loggedIn").equals(true)) {
                responseData.put("message", "Sessionen har gått ut, logga in igen");
                return responseData;
            }

            UserProfile profile = (UserProfile) req.attribute("profile");
            Long birthYear = null;
            Gender gender = null;
            String region = null;
            boolean verified = false;
            if (profile != null) {
                birthYear = (Long) profile.getAttributes().get("birth_year");
                gender = (Gender) profile.getAttributes().get("gender");
                region = (String) profile.getAttributes().get("region");
                verified = (Boolean) req.attribute("verified");
            }
            String genderString = gender != null ? gender.toString() : null;
            Integer birthYearInt = birthYear != null ? birthYear.intValue() : null;

            String userId = req.attribute("userId");
            String message = parliament.vote(beslut_id, userId, vote.compareTo("for") == 0, genderString, birthYearInt, region, verified);
            responseData.put("message", message);
            return responseData;
        });

        get("/api/user-votes/:id", "application/json", (req, res) ->
            parliament.getUserVoteCounts(req.params("id")).toString());

        post("/api/category-votes/:id", "application/json", (req, res) -> {
            JSONObject result = new JSONObject();
            String id = req.params("id");
            JSONObject categoryJsonObject = new JSONObject(req.body());
            JSONObject categoryJsonObject2 = categoryJsonObject.getJSONObject("categories");

            JSONObject categoryJsonObjectIncluded = new JSONObject();
            for (String key : categoryJsonObject2.keySet()) {
                JSONArray jsonArray = new JSONArray();
                for (String value : categoryJsonObject2.getJSONObject(key).keySet()) {
                    if (categoryJsonObject2.getJSONObject(key).getBoolean(value)) {
                        jsonArray.put(value);
                    }
                }
                categoryJsonObjectIncluded.put(key, jsonArray);
            }

            List<Integer> votes = parliament.getCategoryVotes(id, categoryJsonObjectIncluded);
            result.put("votes_for", votes.get(0));
            result.put("votes_against", votes.get(1));

            Map<String, Map<String, List<Integer>>> hypoVotes = new HashMap<>();
            for (String key : categoryJsonObject2.keySet()) {
                Map<String, List<Integer>> integers = new HashMap<>();
                for (String value : categoryJsonObject2.getJSONObject(key).keySet()) {
                    JSONObject tempCategoryVoting = new JSONObject(categoryJsonObjectIncluded.toString());
                    tempCategoryVoting.remove(key);
                    JSONArray tempJsonArray = new JSONArray();
                    tempJsonArray.put(value);
                    tempCategoryVoting.put(key, tempJsonArray);
                    integers.put(value, parliament.getCategoryVotes(id, tempCategoryVoting));
                }
                hypoVotes.put(key, integers);
            }

            result.put("hypo_votes", hypoVotes);
            return result;
        });

        post("/api/add-highlight/:id", (req, res) -> {
            parliament.addHighlight(req.params("id"));
            return "ok";
        });

        post("/api/remove-highlight/:id", (req, res) -> {
            parliament.removeHighlight(req.params("id"));
            return "ok";
        });

        get("/api/member-votes/:id", "application/json", (req, res) -> {
            res.type("application/json");
            JSONObject result = parliament.getMemberVotes(req.params("id"));
            if (result == null) {
                res.status(404);
                return new JSONArray().toString();
            }
            return result.toString();
        });

        post("/api/remove-all-information", (req, res) -> {
            res.type("application/json");
            String userId = req.attribute("userId");

            var client = HttpClient.newHttpClient();

            String KEYCLOAK_URL = dotenv.get("KEYCLOAK_URL");
            String REALM = dotenv.get("KEYCLOAK_REALM");
            String CLIENT_ID = dotenv.get("MANAGEMENT_CLIENT_ID");
            String CLIENT_SECRET = dotenv.get("MANAGEMENT_CLIENT_SECRET");
            try {
                HttpRequest tokenReq = HttpRequest.newBuilder()
                    .uri(URI.create(KEYCLOAK_URL + "/realms/" + REALM + "/protocol/openid-connect/token"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(
                        "grant_type=client_credentials" +
                        "&client_id=" + CLIENT_ID +
                        "&client_secret=" + CLIENT_SECRET))
                    .build();

                var tokenResp = client.send(tokenReq, HttpResponse.BodyHandlers.ofString());
                String token = new JSONObject(tokenResp.body()).getString("access_token");
                HttpRequest deleteReq = HttpRequest.newBuilder()
                    .uri(URI.create(KEYCLOAK_URL + "/admin/realms/" + REALM + "/users/" + userId))
                    .header("Authorization", "Bearer " + token)
                    .DELETE()
                    .build();
                client.send(deleteReq, HttpResponse.BodyHandlers.ofString());
                res.status(200);
                return "Tog bort ditt konto";

            } catch (Exception e) {
                log.error("Failed to delete Keycloak user {}: {}", userId, e.getMessage());
                res.status(500);
                return new JSONObject().put("error", "").toString();
            }
        });

        // ------------------------------------------------------------------ //
        //  Sweden-specific API endpoints
        // ------------------------------------------------------------------ //

        if ("sweden".equals(parliament.getConfig().name)) {
            SwedenParliament sweden = (SwedenParliament) parliament;

            get("/api/parliament-votes/:id", "application/json", (req, res) -> {
                JSONObject result = parliament.getParliamentVoteCounts(req.params("id"));
                if (result == null) {
                    res.status(404);
                    return new JSONArray();
                }
                return result;
            });

            post("/api/generate_ai_summary", (request, response) -> {
                JSONObject json = new JSONObject(request.body());
                if (!json.has("betankandeId")) {
                    response.status(400);
                    return "Invalid request";
                }

                String betankId = json.getString("betankandeId");
                String humanId = sweden.getSwedenQuery().getBetankande(betankId, true).getString("human_id");

                if (humanId == null) {
                    response.status(400);
                    return "Could not find betank in DB";
                }

                String pythonCommand = dotenv.get("PYTHON_CMD");
                log.info("Generating AI summary, betankId={} humanId={}", betankId, humanId);
                ProcessBuilder processBuilder = new ProcessBuilder(pythonCommand, "prompt_engineering.py", betankId, humanId);
                processBuilder.redirectErrorStream(true);
                Process process = processBuilder.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    log.info("[python] {}", line);
                }

                response.status(200);
                return "Starting generation...";
            });

            post("/api/doc-votes", (req, res) -> {
                JSONObject json = new JSONObject(req.body());
                JSONArray ids = json.getJSONArray("ids");
                String userId = req.attribute("userId");
                JSONObject result = new JSONObject();

                for (int i = 0; i < ids.length(); i++) {
                    String id = ids.getString(i);
                    JSONObject entry = parliament.getUserVoteCounts(id);
                    entry.put("alreadyVoted", userId != null && parliament.alreadyVoted(id.toLowerCase(), userId));
                    result.put(id, entry);
                }
                return result;
            });

            post("/api/motioner", (req, res) -> {
                JSONObject json = new JSONObject(req.body());
                int num = json.optInt("num", 0);
                String searchTerm = json.optString("search_term", "");
                String authorFilter = json.optString("author_filter", "");
                String partyFilter = json.optString("party_filter", "");
                String dateFromStr = json.optString("date_from", "");
                String dateToStr = json.optString("date_to", "");
                String passedFilter = json.optString("passed_filter", "");

                LocalDate dateFrom = dateFromStr.isEmpty() ? null : LocalDate.parse(dateFromStr);
                LocalDate dateTo = dateToStr.isEmpty() ? null : LocalDate.parse(dateToStr);

                Statistics stats = new Statistics(sweden.getSwedenQuery().getDataSource());
                JSONObject result = stats.getFilteredMotioner(num, 21, searchTerm, authorFilter, partyFilter, dateFrom, dateTo, passedFilter);

                JSONArray motioner = result.getJSONArray("data");
                for (int i = 0; i < motioner.length(); i++) {
                    JSONObject motion = motioner.getJSONObject(i);
                    motion.put("betankanden", stats.getBetankandenForMotion(motion.getString("id")));
                }

                return result;
            });

            post("/api/propositioner", (req, res) -> {
                JSONObject json = new JSONObject(req.body());
                int num = json.optInt("num", 0);
                String searchTerm = json.optString("search_term", "");
                String dateFromStr = json.optString("date_from", "");
                String dateToStr = json.optString("date_to", "");
                String passedFilter = json.optString("passed_filter", "");

                LocalDate dateFrom = dateFromStr.isEmpty() ? null : LocalDate.parse(dateFromStr);
                LocalDate dateTo = dateToStr.isEmpty() ? null : LocalDate.parse(dateToStr);

                Statistics stats = new Statistics(sweden.getSwedenQuery().getDataSource());
                return stats.getFilteredPropositioner(num, 21, searchTerm, dateFrom, dateTo, passedFilter);
            });

            get("/api/motion-filters", (req, res) -> {
                Statistics stats = new Statistics(sweden.getSwedenQuery().getDataSource());
                JSONObject result = new JSONObject();
                result.put("parties", stats.getParties());
                result.put("partyMotionCounts", stats.getMotionCountByParty());
                return result;
            });

            get("/api/motion-authors", (req, res) -> {
                int offset = Integer.parseInt(req.queryParamOrDefault("offset", "0"));
                int limit = Integer.parseInt(req.queryParamOrDefault("limit", "21"));
                Statistics stats = new Statistics(sweden.getSwedenQuery().getDataSource());
                return stats.getMotionAuthors(offset, limit);
            });
        }

        // ------------------------------------------------------------------ //
        //  EU Parliament-specific API endpoints
        // ------------------------------------------------------------------ //

        if ("eu".equals(parliament.getConfig().name)) {
            get("/api/admin/search-upcoming", "application/json", (req, res) -> {
                res.type("application/json");
                String q = req.queryParams("q");
                if (q == null || q.isBlank()) return new JSONArray().toString();
                return EuProposalQuery.searchUpcomingProposals(q).toString();
            });

            post("/api/admin/link-upcoming", "application/json", (req, res) -> {
                res.type("application/json");
                JSONObject json = new JSONObject(req.body());
                JSONObject responseData = new JSONObject();
                if (!json.has("finishedGroupId") || !json.has("upcomingVoteId")) {
                    res.status(400);
                    responseData.put("message", "Missing finishedGroupId or upcomingVoteId");
                    return responseData.toString();
                }
                String finishedGroupId = json.getString("finishedGroupId");
                String upcomingVoteId = json.getString("upcomingVoteId");
                EuProposalQuery.linkUpcomingToFinished(finishedGroupId, upcomingVoteId);
                responseData.put("message", "Linked " + upcomingVoteId + " → " + finishedGroupId);
                return responseData.toString();
            });
        }
    }
}
