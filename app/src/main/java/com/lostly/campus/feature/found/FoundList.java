package com.lostly.campus.feature.found;

import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.Categories;
import com.lostly.campus.data.SearchText;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.ui.CategoryUi;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rules for the found list that do not need Android, so they run in unit tests.
 * The screen turns each Firestore document into a {@link Report}, then uses this class.
 */
public final class FoundList {
    /** Each category key's English, Turkish and Arabic names, normalised once rather than per report and keystroke. */
    private static final Map<String, String> CATEGORY_NAMES = new HashMap<>();
    static {
        for (String key : Categories.KEYS) CATEGORY_NAMES.put(key, SearchText.normalize(CategoryUi.allNames(key)));
    }
    /** The same for campus places, so a report stored as "library" is found by "Kütüphane" too. */
    private static final Map<String, String> PLACE_NAMES = new HashMap<>();
    static {
        for (String key : CampusPlaces.KEYS) PLACE_NAMES.put(key, SearchText.normalize(CampusPlaces.allNames(key)));
    }

    private FoundList() { }

    /** The fields of one report the list needs. Missing fields are kept as null. */
    public static final class Report {
        public final String id;
        public final String type;
        public final String title;
        public final String description;
        public final String category;
        public final String location;
        public final String eventDate;
        public final String status;
        /** Firebase UID of the person who posted it. */
        public final String ownerId;
        /** The email the owner chose to share; null when not shared. */
        public final String contactEmail;
        /** The WhatsApp number the owner chose to share ("+905321234567"); null when not shared. */
        public final String contactWhatsapp;
        /** "dropoff" or "keep"; null (older reports) means keep. */
        public final String handover;
        /** Where a dropped-off item is: a CampusPlaces key or typed text; null otherwise. */
        public final String dropoffPlace;
        public final String dropoffNote;

        public Report(String id, String type, String title, String description, String category,
                      String location, String eventDate, String status, String ownerId, String contactEmail,
                      String contactWhatsapp, String handover, String dropoffPlace, String dropoffNote) {
            this.id = id;
            this.type = type;
            this.title = title;
            this.description = description;
            this.category = category;
            this.location = location;
            this.eventDate = eventDate;
            this.status = status;
            this.ownerId = ownerId;
            this.contactEmail = contactEmail;
            this.contactWhatsapp = contactWhatsapp;
            this.handover = handover;
            this.dropoffPlace = dropoffPlace;
            this.dropoffNote = dropoffNote;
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

    /**
     * Keeps the reports that match every filter, in the same order. {@code query} is matched against
     * title, description, location, category key or the category's English, Turkish or Arabic name (the screen
     * shows the name, so typing what is shown works in every language), ignoring case, Turkish letters and accents
     * (see {@link SearchText#normalize}); blank means no text filter.
     * An empty {@code categoryKey} means all categories. {@code hideReturned} drops returned items.
     */
    public static List<Report> filter(List<Report> reports, String query, String categoryKey, boolean hideReturned) {
        if (reports == null) return Collections.emptyList();
        String needle = SearchText.normalize(query);
        boolean anyCategory = categoryKey == null || categoryKey.isEmpty();
        List<Report> matches = new ArrayList<>();
        for (Report report : reports) {
            if (report == null) continue;
            if (!anyCategory && !categoryKey.equals(report.category)) continue;
            if (hideReturned && isReturned(report)) continue;
            if (!needle.isEmpty() && !matchesText(report, needle)) continue;
            matches.add(report);
        }
        return matches;
    }

    private static boolean matchesText(Report report, String needle) {
        return SearchText.normalize(report.title).contains(needle)
                || SearchText.normalize(report.description).contains(needle)
                || SearchText.normalize(report.location).contains(needle)
                || (report.location != null
                        && PLACE_NAMES.getOrDefault(report.location.trim(), "").contains(needle))
                || SearchText.normalize(report.category).contains(needle)
                || (report.category != null
                        && CATEGORY_NAMES.getOrDefault(report.category.trim(), "").contains(needle));
    }

    /** The second line of a row: "Bags · Library · 5 Dec 2026" in the given language. Empty parts are left out. */
    public static String details(Report report, Locale locale) {
        return ReportLabels.join(
                CategoryUi.label(report.category, locale),
                CampusPlaces.label(report.location, locale),
                ReportLabels.date(report.eventDate, locale));
    }

    /** True when the owner has marked the item as given back. */
    public static boolean isReturned(Report report) {
        return "returned".equals(report.status);
    }
}
