package com.lostly.campus.feature.matches;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.data.local.ReportMatch;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class MatchNewsTest {
    private final ReportMatch walletAtLibrary = match("L1", "F1");
    private final ReportMatch walletAtGate = match("L1", "F2");
    private final ReportMatch keys = match("L2", "F3");

    private static ReportMatch match(String lostId, String foundId) {
        ReportMatch match = new ReportMatch();
        match.lostId = lostId;
        match.foundId = foundId;
        return match;
    }

    @Test public void everythingIsFreshAtFirst_inTheSameOrder() {
        List<ReportMatch> all = Arrays.asList(walletAtLibrary, keys);
        assertEquals(all, MatchNews.fresh(all, Collections.emptySet()));
    }

    @Test public void anAnnouncedPairIsNotAnnouncedAgain() {
        List<ReportMatch> fresh = MatchNews.fresh(Arrays.asList(walletAtLibrary, keys),
                new HashSet<>(Arrays.asList(MatchNews.key(walletAtLibrary), MatchNews.key(keys))));
        assertTrue(fresh.isEmpty());
    }

    @Test public void aSecondFoundItemForTheSameLostReportIsFresh() {
        assertEquals(Collections.singletonList(walletAtGate), MatchNews.fresh(
                Arrays.asList(walletAtLibrary, walletAtGate), Collections.singleton(MatchNews.key(walletAtLibrary))));
    }
}
