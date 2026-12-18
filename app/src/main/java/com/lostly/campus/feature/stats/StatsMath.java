package com.lostly.campus.feature.stats;

import com.lostly.campus.data.local.CategoryStatsRow;
import java.util.List;

/** Totals and bar lengths for the statistics screen, in plain Java so they run in unit tests. */
public final class StatsMath {
    private StatsMath() { }

    /** All open lost reports across the categories; a null list counts as 0. */
    public static int totalLost(List<CategoryStatsRow> rows) {
        int sum = 0;
        if (rows == null) return sum;
        for (CategoryStatsRow row : rows) sum += row.lost;
        return sum;
    }

    /** All open found reports across the categories; a null list counts as 0. */
    public static int totalFound(List<CategoryStatsRow> rows) {
        int sum = 0;
        if (rows == null) return sum;
        for (CategoryStatsRow row : rows) sum += row.found;
        return sum;
    }

    /** The biggest category total, or 0 for an empty or null list. */
    public static int maxTotal(List<CategoryStatsRow> rows) {
        int max = 0;
        if (rows == null) return max;
        for (CategoryStatsRow row : rows) max = Math.max(max, row.total);
        return max;
    }

    /** True when there are no open reports at all. */
    public static boolean isEmpty(List<CategoryStatsRow> rows) {
        return maxTotal(rows) == 0;
    }

    /**
     * Bar length as a whole percent of the biggest category (0 to 100), rounded to the nearest.
     * A category with at least one report always gets at least 1, so its bar stays visible.
     */
    public static int barPercent(int total, int max) {
        if (total <= 0 || max <= 0) return 0;
        int percent = Math.round(total * 100f / max);
        return Math.max(1, Math.min(100, percent));
    }
}
