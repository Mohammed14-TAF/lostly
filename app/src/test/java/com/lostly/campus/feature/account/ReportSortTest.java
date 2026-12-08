package com.lostly.campus.feature.account;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class ReportSortTest {
    @Test public void newerReportsComeFirst() {
        List<Long> times = new ArrayList<>(Arrays.asList(100L, 300L, 200L));
        times.sort(ReportSort::newestFirst);
        assertEquals(Arrays.asList(300L, 200L, 100L), times);
    }

    @Test public void justPostedReportsWithoutServerTimeComeFirst() {
        List<Long> times = new ArrayList<>(Arrays.asList(100L, null, 300L));
        times.sort(ReportSort::newestFirst);
        assertEquals(Arrays.asList(null, 300L, 100L), times);
    }
}
