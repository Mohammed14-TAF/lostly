package com.lostly.campus.feature.found;

import com.lostly.campus.feature.home.ReportLabels;
import java.util.Locale;

/**
 * What the item details sheet shows, worked out without Android so it runs in unit tests.
 * Every text is trimmed; an empty text means "hide that line".
 */
final class FoundDetails {
    final String title;
    final String category;
    final String location;
    /** The formatted date only; the screen adds "Found on". */
    final String date;
    final String description;
    final boolean returned;

    private FoundDetails(String title, String category, String location, String date,
                         String description, boolean returned) {
        this.title = title;
        this.category = category;
        this.location = location;
        this.date = date;
        this.description = description;
        this.returned = returned;
    }

    static FoundDetails of(FoundList.Report report, Locale locale) {
        return new FoundDetails(
                clean(report.title),
                clean(ReportLabels.category(report.category)),
                clean(report.location),
                clean(ReportLabels.date(clean(report.eventDate), locale)),
                clean(report.description),
                FoundList.isReturned(report));
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
