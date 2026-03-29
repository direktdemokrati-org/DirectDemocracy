package com.direkt_company.app.query.eu;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

import com.direkt_company.app.model.base.ParliamentMember;
import com.direkt_company.app.model.base.ParliamentMemberVote;

import io.ebean.DB;

/**
 * EU-specific MEP (Member of European Parliament) vote queries.
 */
public class MepQuery {

    public static JSONObject getMepVotesForVoteId(String voteId) {
        JSONObject result = new JSONObject();
        JSONArray votesFor = new JSONArray();
        JSONArray votesAgainst = new JSONArray();
        JSONArray votesAbstention = new JSONArray();

        List<ParliamentMemberVote> mepVotes = DB.find(ParliamentMemberVote.class)
                .where().eq("proposalId", voteId).findList();

        for (ParliamentMemberVote mv : mepVotes) {
            String memberId = mv.getMemberId();

            ParliamentMember mep = DB.find(ParliamentMember.class)
                    .where().eq("id", memberId).findOne();

            JSONObject mepInfo = new JSONObject();
            mepInfo.put("mep_id", memberId);
            mepInfo.put("vote_type", mv.getVoteType());

            if (mep != null) {
                JSONObject extra = mep.getExtra() != null ? new JSONObject(mep.getExtra()) : new JSONObject();
                mepInfo.put("name", mep.getName());
                mepInfo.put("gender", mep.getGender());
                mepInfo.put("bday", mep.getBirthYear());
                mepInfo.put("country", mep.getCountry());
                mepInfo.put("eu_party", mep.getGroupName());
                mepInfo.put("eu_party_abbr", extra.optString("euParliamentPoliticalGroupAbbr", null));
                mepInfo.put("country_party", mep.getParty());
                mepInfo.put("country_party_abbr", extra.optString("countryPoliticalGroupAbbr", null));
                mepInfo.put("profile_pic_url", mep.getProfilePicUrl());
            }

            switch (mv.getVoteType()) {
                case "for"        -> votesFor.put(mepInfo);
                case "against"    -> votesAgainst.put(mepInfo);
                case "abstention" -> votesAbstention.put(mepInfo);
            }
        }

        result.put("for", votesFor);
        result.put("against", votesAgainst);
        result.put("abstention", votesAbstention);
        return result;
    }
}
