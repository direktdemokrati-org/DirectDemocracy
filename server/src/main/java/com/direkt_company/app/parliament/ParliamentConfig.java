package com.direkt_company.app.parliament;

public class ParliamentConfig {
    public final String name;          // "sweden" | "eu"
    public final String upcomingPath;  // URL pattern for upcoming proposals page
    public final String finishedPath;  // URL pattern for finished proposals page
    public final String votePath;      // URL pattern for vote page  (e.g. "/votering/:id")
    public final String resultPath;    // URL pattern for result page (e.g. "/resultat/:id")

    public ParliamentConfig(String name, String upcomingPath, String finishedPath,
                            String votePath, String resultPath) {
        this.name = name;
        this.upcomingPath = upcomingPath;
        this.finishedPath = finishedPath;
        this.votePath = votePath;
        this.resultPath = resultPath;
    }

    /** Encode a proposal id into a URL path for voting, e.g. "/votering/abc123". */
    public String voteUrl(String proposalId) {
        return votePath.replace(":id", proposalId);
    }

    /** Encode a proposal id into a URL path for results, e.g. "/resultat/abc123". */
    public String resultUrl(String proposalId) {
        return resultPath.replace(":id", proposalId);
    }
}
