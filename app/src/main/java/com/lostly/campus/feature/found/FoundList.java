package com.lostly.campus.feature.found;

import com.lostly.campus.feature.home.ReportLabels;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Rules for the found list that do not need Android, so they run in unit tests.
 * The screen turns each Firestore document into a {@link Report}, then uses this class.
 */
public final class FoundList {
    private FoundList() { }

    /** The fields of one report the list needs. Missing fields are kept as null. */
    public static final class Report {
        public final String id;
        public final String type;
        public final String title;
        public final String category;
        public final String location;
        public final String eventDate;
        public final String status;

        public Report(String id, String type, String title, String category,
                      String location, String eventDate, String status) {
            this.id = id;
            this.type = type;
            this.title = title;
            this.category = category;
            this.location = location;
            this.eventDate = eventDate;
            this.status = status;
        }
    }

    /**
     * Keeps only found reports, in the same order. latest() returns lost and found together
     * (at most 50), so the list may show fewer than 50 items.
     */
    public static List<Report> onlyFound(List<Report> reports) {
        if (reports == null) return Collections.emptyList();
        List<Report> found = new ArrayList<>();
        for (Report report : reports) {
            if (report != null && "found".equals(report.type)) found.add(report);
        }
        return found;
    }

    /** The second line of a row: "Bags · Library · 5 Dec 2026". Empty parts are left out. */
    public static String details(Report report, Locale locale) {
        return ReportLabels.join(
                ReportLabels.category(report.category),
                report.location,
                ReportLabels.date(report.eventDate, locale));
    }

    /** True when the owner has marked the item as given back. */
    public static boolean isReturned(Report report) {
        return "returned".equals(report.status);
    }
}
