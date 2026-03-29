package com.direkt_company.app;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import javax.sql.DataSource;

import org.json.JSONArray;
import org.json.JSONObject;

import com.direkt_company.app.model.base.CategoryVoting;
import com.direkt_company.app.model.base.UserVotes;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import io.ebean.DB;
import io.ebean.Expr;
import io.ebean.ExpressionList;

public class DbHandler {
    private static HikariDataSource dataSource;
    private String salt = "mQTcwNf6K22d7Fu";
    private String url;

    public DbHandler(String db, String host, String port, String user, String password) throws SQLException
    {
        try{
            HikariConfig config = new HikariConfig();
            url = String.format("jdbc:mysql://%s:%s/%s", host, port, db);
            config.setJdbcUrl(url);
            config.setUsername(user);
            config.setPassword(password);
            config.setMaximumPoolSize(10);
            config.setMinimumIdle(2);
            config.setIdleTimeout(30000);
            config.setConnectionTimeout(20000);
            config.setLeakDetectionThreshold(2000);
            dataSource = new HikariDataSource(config);
        }catch(Exception e)
        {
            throw new SQLException("Couldn't load database", "whatever", e);
        }
    }

    public String getUrl() {
        return url;
    }

    public boolean alreadyVoted(String id, String email) {
        try(Connection conn = dataSource.getConnection();
                PreparedStatement checkIfAlreadyVoted = conn.prepareStatement("SELECT COUNT(*) FROM user_voted WHERE proposal_id = ? AND user_id = ?")) {

            String hashedUsername = Util.sha256(email + salt);
            checkIfAlreadyVoted.setString(1, id);
            checkIfAlreadyVoted.setString(2, hashedUsername);
            ResultSet res = checkIfAlreadyVoted.executeQuery();
            res.next();
            int previousVotes = res.getInt(1);
            if(previousVotes == 1)
            {
                return true;
            }

        }catch(SQLException e)
        {
            e.printStackTrace();
            return false;
        }
        return false;
    }

    public boolean insertCategoryVoting(String beslutId, boolean agreed, String gender, Integer birthYear, String region, boolean verified) {
        ExpressionList<CategoryVoting> q = DB.find(CategoryVoting.class)
            .where()
            .eq("proposalId", beslutId);

        if (gender == null) {
            q.isNull("kon");
        } else {
            q.eq("kon", gender);
        }

        if (region == null) {
            q.isNull("location");
        } else {
            q.eq("location", region);
        }

        Integer ageBucket = Util.getAgeBucket(birthYear);
        if (ageBucket == null) {
            q.isNull("ageBucket");
        } else {
            q.eq("ageBucket", ageBucket);
        }

        q.eq("verified", verified);

        CategoryVoting categoryVoting = q.findOne();

        if (categoryVoting == null) {
            categoryVoting = new CategoryVoting();
            categoryVoting.setProposalId(beslutId);
            categoryVoting.setKon(gender);
            categoryVoting.setLocation(region);
            categoryVoting.setAgeBucket(Util.getAgeBucket(birthYear));
            categoryVoting.setVerified(verified);
            categoryVoting.setVotesFor(0);
            categoryVoting.setVotesAgainst(0);
        }
        if (agreed) {
            categoryVoting.setVotesFor(categoryVoting.getVotesFor() + 1);
        } else {
            categoryVoting.setVotesAgainst(categoryVoting.getVotesAgainst() + 1);
        }

        categoryVoting.save();

        return true;
    }

    public String voteOnForslag(String id, String email, boolean agreed, String gender, Integer birthYear, String region, boolean verified)
    {
        id = id.toLowerCase();

        if(alreadyVoted(id, email)) {
            return "Du har redan röstat på det här förslaget.";
        }
        if(!insertCategoryVoting(id, agreed, gender, birthYear, region, verified)) {
            return "Server fel";
        }

        try(Connection conn = dataSource.getConnection();
                PreparedStatement checkIfBeslutVotingExists = conn.prepareStatement("SELECT COUNT(*) FROM user_votes WHERE proposal_id = ?;")) {

            checkIfBeslutVotingExists.setString(1, id);
            ResultSet res = checkIfBeslutVotingExists.executeQuery();
            res.next();
            int count = res.getInt(1);
            if(count == 0)
            {
                PreparedStatement insertBeslutVoting = conn.prepareStatement("INSERT INTO user_votes (proposal_id, votes_for, votes_against) VALUES (?, 0, 0)");
                insertBeslutVoting.setString(1, id);
                insertBeslutVoting.execute();
            }
        }catch(SQLException e)
        {
            e.printStackTrace();
            return "Server error";
        }

        try(Connection conn = dataSource.getConnection()) {
            PreparedStatement voteStmt;
            if(agreed) {
                voteStmt = conn.prepareStatement("UPDATE user_votes SET votes_for = votes_for + 1 WHERE proposal_id = ?;");
            } else {
                voteStmt = conn.prepareStatement("UPDATE user_votes SET votes_against = votes_against + 1 WHERE proposal_id = ?;");
            }
            voteStmt.setString(1, id);
            voteStmt.execute();
            if (id.contains(":")) {
                String betankId = id.split(":")[0];
                PreparedStatement updateBetankStmt = conn.prepareStatement("UPDATE betankande SET votes = votes + 1 WHERE id=?");
                updateBetankStmt.setString(1, betankId);
                updateBetankStmt.execute();
            }

            PreparedStatement setUserVoted = conn.prepareStatement("INSERT INTO user_voted (proposal_id, user_id) VALUES (?, ?);");
            String hashedUsername = Util.sha256(email + salt);
            setUserVoted.setString(1, id);
            setUserVoted.setString(2, hashedUsername);
            setUserVoted.execute();
        }catch(SQLException e)
        {
            e.printStackTrace();
            return "Server error";
        }

        return "Röstade för beslut";
    }

    public int getVotesFor(String id) {
        try(Connection conn = dataSource.getConnection();
            PreparedStatement checkIfAlreadyVoted = conn.prepareStatement("SELECT votes_for FROM user_votes WHERE proposal_id = ?")) {

            checkIfAlreadyVoted.setString(1, id);
            ResultSet res = checkIfAlreadyVoted.executeQuery();
            res.next();
            int votes = res.getInt(1);
            return votes;
        }catch(SQLException e)
        {
            return -1;
        }
    }

    public int getVotesAgainst(String id) {
        try(Connection conn = dataSource.getConnection();
            PreparedStatement checkIfAlreadyVoted = conn.prepareStatement("SELECT votes_against FROM user_votes WHERE proposal_id = ?")) {

            checkIfAlreadyVoted.setString(1, id);
            ResultSet res = checkIfAlreadyVoted.executeQuery();
            res.next();
            int votes = res.getInt(1);
            return votes;
        }catch(SQLException e)
        {
            return -1;
        }
    }

    public List<Integer> getCategoryUserVotes(String id, JSONObject categories) {
        int votes_for = 0, votes_against = 0;

        ExpressionList<CategoryVoting> where = DB.find(CategoryVoting.class)
            .where()
            .eq("proposalId", id);

        BiConsumer<String, JSONArray> addFilter = (prop, arr) -> {
            int n = arr.length();
            if (n == 0) return;
            boolean hasNull = false;
            List<Object> vals = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                if ("null".equalsIgnoreCase(arr.get(i).toString())) {
                    hasNull = true;
                    continue;
                }
                vals.add(arr.get(i));
            }
            if(hasNull) {
                where.or(
                    Expr.in(prop, vals),
                    Expr.isNull(prop)
                );
            } else {
                where.in(prop, vals);
            }
        };

        Map<String, JSONArray> lowerKeys = new HashMap<>();
        for (String key : categories.keySet()) {
            lowerKeys.put(key.toLowerCase(), categories.getJSONArray(key));
        }

        if (lowerKeys.containsKey("kon")) {
            addFilter.accept("kon", lowerKeys.get("kon"));
        }
        if (lowerKeys.containsKey("lokation")) {
            addFilter.accept("location", lowerKeys.get("lokation"));
        }
        if (lowerKeys.containsKey("ålder")) {
            JSONArray ageBucketJsonArray = new JSONArray();
            for(Object ageItem : lowerKeys.get("ålder")) {
                String ageItemString = (String) ageItem;
                if (ageItemString.equalsIgnoreCase("null")) {
                    ageBucketJsonArray.put("null");
                } else {
                    ageBucketJsonArray.put(Util.getAgeBucketByAge(Integer.valueOf(ageItemString)));
                }
            }
            addFilter.accept("ageBucket", ageBucketJsonArray);
        }

        if (lowerKeys.containsKey("verifierad")) {
            JSONArray verifiedArray = new JSONArray();
            for(Object value : lowerKeys.get("verifierad")) {
                String valueString = (String) value;
                verifiedArray.put(Boolean.parseBoolean(valueString));
            }
            addFilter.accept("verified", verifiedArray);
        }
        List<CategoryVoting> rows = where.findList();

        for (CategoryVoting r : rows) {
            votes_for     += r.getVotesFor();
            votes_against += r.getVotesAgainst();
        }

        return Arrays.asList(votes_for, votes_against);
    }

    /**
     * Returns citizen vote counts for a proposal. Used by all parliament implementations.
     * Returns {votesFor, votesAgainst} as an int array.
     */
    public int[] getUserVotes(String proposalId) {
        UserVotes uv = DB.find(UserVotes.class).where().eq("proposalId", proposalId).findOne();
        return new int[]{
            uv != null ? uv.getVotesFor() : 0,
            uv != null ? uv.getVotesAgainst() : 0
        };
    }

    public DataSource getDataSource() {
        return dataSource;
    }
}
