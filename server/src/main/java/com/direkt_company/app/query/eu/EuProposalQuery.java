package com.direkt_company.app.query.eu;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONObject;

import com.direkt_company.app.model.base.Proposal;
import com.direkt_company.app.model.base.UserVotes;
import com.direkt_company.app.query.ProposalQuery;

import io.ebean.DB;

/**
 * EU Parliament-specific query logic built on top of shared base-table queries.
 * Generic Proposal access is delegated to {@link com.direkt_company.app.query.ProposalQuery}.
 */
public class EuProposalQuery {

    /** EU vote IDs encode the plenary meeting date: MTG-PL-YYYY-MM-DD-... */
    private static final Pattern DATE_IN_VOTE_ID = Pattern.compile("MTG-PL-(\\d{4}-\\d{2}-\\d{2})-");

    private static LocalDate meetingDate(Proposal p) {
        if (p.getVoteId() == null) return null;
        Matcher m = DATE_IN_VOTE_ID.matcher(p.getVoteId());
        return m.find() ? LocalDate.parse(m.group(1)) : null;
    }

    public static JSONArray getSortedEuGroups(String sortOption, boolean upcoming, int offset, String searchTerm) {
        List<Proposal> all = ProposalQuery.findAll(searchTerm);

        LocalDate today = LocalDate.now();
        Map<String, List<Proposal>> byGroup = new LinkedHashMap<>();
        for (Proposal p : all) {
            if (p.isMoved()) continue;
            boolean isFinished = p.getOutcome() != null;
            if (upcoming && isFinished) continue;
            if (!upcoming && !isFinished) continue;
            byGroup.computeIfAbsent(p.getBetankandeId(), k -> new ArrayList<>()).add(p);
        }

        class Row {
            String id;
            String title;
            LocalDate date;
            int length;
            int votes;
        }

        List<Row> rows = new ArrayList<>();
        for (Map.Entry<String, List<Proposal>> e : byGroup.entrySet()) {
            List<Proposal> ps = e.getValue();
            LocalDate firstDate = ps.stream()
                    .map(EuProposalQuery::meetingDate)
                    .filter(Objects::nonNull)
                    .min(LocalDate::compareTo)
                    .orElse(today);

            Row r = new Row();
            r.id = e.getKey();
            r.title = ps.get(0).getTitle();
            r.date = firstDate;
            r.length = ps.size();

            if (upcoming && firstDate.isBefore(today.minusDays(7))) continue;

            UserVotes uv = DB.find(UserVotes.class).where().eq("proposalId", r.id).findOne();
            r.votes = (uv != null) ? Objects.requireNonNullElse(uv.getVotesFor(), 0) + Objects.requireNonNullElse(uv.getVotesAgainst(), 0) : 0;
            rows.add(r);
        }

        if ("date".equalsIgnoreCase(sortOption)) {
            rows.sort(upcoming
                    ? Comparator.comparing(a -> a.date)
                    : Comparator.comparing((Row a) -> a.date).reversed());
        } else if ("votes".equalsIgnoreCase(sortOption)) {
            rows.sort(Comparator.comparingInt((Row a) -> a.votes).reversed()
                    .thenComparing(a -> a.date));
        } else {
            return new JSONArray();
        }

        int from = Math.max(0, offset * 15);
        int to = Math.min(rows.size(), from + 15);
        if (from >= to) return new JSONArray();

        JSONArray out = new JSONArray();
        for (Row r : rows.subList(from, to)) {
            JSONObject obj = new JSONObject();
            obj.put("id", r.id);
            obj.put("title", r.title);
            obj.put("date", r.date.toString());
            obj.put("length", r.length);
            obj.put("votes", r.votes);
            out.put(obj);
        }
        return out;
    }

    public static JSONObject getProposalGroup(String groupId) {
        List<Proposal> proposals = ProposalQuery.getByGroup(groupId);

        JSONObject returnObject = new JSONObject();
        JSONArray arr = new JSONArray();
        JSONArray doc_urls = new JSONArray();
        JSONArray upcoming_vote_ids = new JSONArray();
        for (Proposal p : proposals) {
            JSONObject extra = p.getExtra() != null ? new JSONObject(p.getExtra()) : new JSONObject();
            JSONObject obj = new JSONObject();
            obj.put("id", p.getVoteId());
            obj.put("vote_id", p.getVoteId());
            obj.put("betankande_id", p.getBetankandeId());
            obj.put("title", p.getTitle());
            obj.put("method", extra.optString("method", null));
            obj.put("outcome", p.getOutcome());
            obj.put("doc_url", p.getDocUrl());
            obj.put("part_label", extra.optString("partLabel", null));
            obj.put("votes_for", p.getVotesFor());
            obj.put("votes_against", p.getVotesAgainst());
            obj.put("votes_abstentions", p.getVotesAbstain());
            obj.put("date", p.getCreatedAt());
            obj.put("upcoming_vote_id", p.getUpcomingVoteId());
            doc_urls.put(p.getDocUrl());
            upcoming_vote_ids.put(p.getUpcomingVoteId());
            arr.put(obj);
        }

        returnObject.put("groupId", groupId);
        returnObject.put("proposals", arr);
        returnObject.put("docUrls", doc_urls);
        returnObject.put("upcomingVoteIds", upcoming_vote_ids);
        return returnObject;
    }

    public static JSONArray searchUpcomingProposals(String q) {
        JSONArray arr = new JSONArray();
        for (Proposal p : ProposalQuery.searchUpcoming(q, 10)) {
            JSONObject obj = new JSONObject();
            obj.put("vote_id", p.getVoteId());
            obj.put("betankande_id", p.getBetankandeId());
            obj.put("title", p.getTitle());
            obj.put("date", p.getCreatedAt());
            arr.put(obj);
        }
        return arr;
    }

    public static void linkUpcomingToFinished(String finishedGroupId, String upcomingVoteId) {
        DB.sqlUpdate(
                "UPDATE user_votes SET proposal_id = :newId WHERE proposal_id = :oldId")
            .setParameter("newId", finishedGroupId)
            .setParameter("oldId", upcomingVoteId)
            .execute();

        DB.sqlUpdate(
                "UPDATE category_voting SET proposal_id = :newId WHERE proposal_id = :oldId")
            .setParameter("newId", finishedGroupId)
            .setParameter("oldId", upcomingVoteId)
            .execute();

        for (Proposal p : ProposalQuery.getByGroup(finishedGroupId)) {
            if (p.getOutcome() != null) {
                p.setUpcomingVoteId(upcomingVoteId);
                DB.save(p);
            }
        }

        Proposal upcoming = DB.find(Proposal.class).where().eq("voteId", upcomingVoteId).findOne();
        if (upcoming != null) {
            upcoming.setMoved(true);
            DB.save(upcoming);
        }
    }
}
