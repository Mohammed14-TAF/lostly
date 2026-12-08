package com.lostly.campus.feature.account;

/** Ordering for the "My reports" list. Plain Java, so it runs in unit tests. */
final class ReportSort {
    private ReportSort() { }

    /**
     * Newest first by creation time in milliseconds. A report that was just posted has no
     * server time yet (null), so it counts as the newest.
     */
    static int newestFirst(Long first, Long second) {
        if (first == null && second == null) return 0;
        if (first == null) return -1;
        if (second == null) return 1;
        return Long.compare(second, first);
    }
}
