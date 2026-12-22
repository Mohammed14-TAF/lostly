package com.lostly.campus.feature.matches;

import com.lostly.campus.data.local.ReportMatch;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Which possible matches the student has not been told about yet. Plain Java, so it runs in unit tests. */
final class MatchNews {
    private MatchNews() { }

    /** One lost report paired with one found report; the pair is announced once. */
    static String key(ReportMatch match) {
        return match.lostId + "|" + match.foundId;
    }

    /** The matches whose pair is not in {@code announced}, in the same order. */
    static List<ReportMatch> fresh(List<ReportMatch> matches, Set<String> announced) {
        List<ReportMatch> fresh = new ArrayList<>();
        for (ReportMatch match : matches) {
            if (!announced.contains(key(match))) fresh.add(match);
        }
        return fresh;
    }
}
