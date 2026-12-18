package com.lostly.campus.feature.stats;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.data.local.CategoryStatsRow;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

/** Unit tests for the totals and bar lengths of the statistics screen. */
public class StatsMathTest {
    private static CategoryStatsRow row(int lost, int found) {
        CategoryStatsRow row = new CategoryStatsRow();
        row.lost = lost;
        row.found = found;
        row.total = lost + found;
        return row;
    }

    @Test
    public void allZeros_everythingIsZeroAndEmpty() {
        List<CategoryStatsRow> rows = Arrays.asList(row(0, 0), row(0, 0), row(0, 0));
        assertEquals(0, StatsMath.totalLost(rows));
        assertEquals(0, StatsMath.totalFound(rows));
        assertEquals(0, StatsMath.maxTotal(rows));
        assertTrue(StatsMath.isEmpty(rows));
        assertEquals(0, StatsMath.barPercent(0, 0));
    }

    @Test
    public void emptyAndNullLists_areEmpty() {
        assertTrue(StatsMath.isEmpty(Collections.emptyList()));
        assertTrue(StatsMath.isEmpty(null));
        assertEquals(0, StatsMath.totalLost(null));
        assertEquals(0, StatsMath.totalFound(null));
    }

    @Test
    public void oneCategory_getsAFullBar() {
        List<CategoryStatsRow> rows = Arrays.asList(row(2, 1), row(0, 0));
        assertEquals(2, StatsMath.totalLost(rows));
        assertEquals(1, StatsMath.totalFound(rows));
        assertEquals(3, StatsMath.maxTotal(rows));
        assertFalse(StatsMath.isEmpty(rows));
        assertEquals(100, StatsMath.barPercent(3, 3));
        assertEquals(0, StatsMath.barPercent(0, 3));
    }

    @Test
    public void ties_shareTheFullBar() {
        List<CategoryStatsRow> rows = Arrays.asList(row(2, 2), row(1, 3), row(1, 0));
        int max = StatsMath.maxTotal(rows);
        assertEquals(4, max);
        assertEquals(100, StatsMath.barPercent(rows.get(0).total, max));
        assertEquals(100, StatsMath.barPercent(rows.get(1).total, max));
        assertEquals(25, StatsMath.barPercent(rows.get(2).total, max));
    }

    @Test
    public void rounding_goesToTheNearestPercent() {
        assertEquals(33, StatsMath.barPercent(1, 3));
        assertEquals(67, StatsMath.barPercent(2, 3));
        assertEquals(14, StatsMath.barPercent(1, 7));
    }

    @Test
    public void smallShareOfBigTotal_staysVisible() {
        assertEquals(1, StatsMath.barPercent(1, 1000));
    }

    @Test
    public void badInput_isClamped() {
        assertEquals(0, StatsMath.barPercent(-2, 5));
        assertEquals(0, StatsMath.barPercent(3, 0));
        assertEquals(100, StatsMath.barPercent(9, 5));
    }
}
