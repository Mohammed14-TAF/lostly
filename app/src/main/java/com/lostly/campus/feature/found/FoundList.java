package com.lostly.campus.feature.found;

import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.Categories;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.ui.CategoryUi;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Rules for the found list that do not need Android, so they run in unit tests.
 * The screen turns each Firestore document into a {@link Report}, then uses this class.
 */
public final class FoundList {
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    /** Each category key's English, Turkish and Arabic names, normalised once rather than per report and keystroke. */
    private static final Map<String, String> CATEGORY_NAMES = new HashMap<>();
    static {
        for (String key : Categories.KEYS) CATEGORY_NAMES.put(key, normalize(CategoryUi.allNames(key)));
    }
    /** The same for campus places, so a report stored as "library" is found by "Kütüphane" too. */
    private static final Map<String, String> PLACE_NAMES = new HashMap<>();
    static {
        for (String key : CampusPlaces.KEYS) PLACE_NAMES.put(key, normalize(CampusPlaces.allNames(key)));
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

        public Report(String id, String type, String title, String description, String category,
                      String location, String eventDate, String status, String ownerId, String contactEmail) {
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
     * (see {@link #normalize}); blank means no text filter.
     * An empty {@code categoryKey} means all categories. {@code hideReturned} drops returned items.
     */
    public static List<Report> filter(List<Report> reports, String query, String categoryKey, boolean hideReturned) {
        if (reports == null) return Collections.emptyList();
        String needle = normalize(query);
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
        return normalize(report.title).contains(needle)
                || normalize(report.description).contains(needle)
                || normalize(report.location).contains(needle)
                || (report.location != null
                        && PLACE_NAMES.getOrDefault(report.location.trim(), "").contains(needle))
                || normalize(report.category).contains(needle)
                || (report.category != null
                        && CATEGORY_NAMES.getOrDefault(report.category.trim(), "").contains(needle));
    }

    /**
     * Makes search text comparable, so "kutuphane" finds "Kütüphane" and "cafe" finds "Café".
     * Steps, in order: trim; turn I ı İ i into "i" (before lower-casing, since "İ" would become
     * two characters); lower-case with Locale.ROOT; fold ş ğ ç ö ü to s g c o u; drop any other
     * accents (NFD, then remove combining marks). Null becomes "".
     */
    static String normalize(String text) {
        if (text == null) return "";
        String folded = text.trim()
                .replace('I', 'i').replace('ı', 'i').replace('İ', 'i')
                .toLowerCase(Locale.ROOT)
                .replace('ş', 's').replace('ğ', 'g').replace('ç', 'c').replace('ö', 'o').replace('ü', 'u');
        return COMBINING_MARKS.matcher(Normalizer.normalize(folded, Normalizer.Form.NFD)).replaceAll("");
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
