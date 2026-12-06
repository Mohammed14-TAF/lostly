package com.lostly.campus.feature.home;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Turns stored report fields into short display text. Plain Java, so it runs in unit tests. */
public final class ReportLabels {
    private ReportLabels() { }

    /** "bags" becomes "Bags"; empty or missing becomes "". */
    public static String category(String key) {
        if (key == null || key.trim().isEmpty()) return "";
        String value = key.trim();
        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
    }

    /** "2026-12-05" becomes "5 Dec 2026" in the given language; anything else is returned unchanged. */
    public static String date(String isoDate, Locale locale) {
        if (isoDate == null) return "";
        try {
            return LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("d MMM yyyy", locale));
        } catch (DateTimeParseException notADate) {
            return isoDate;
        }
    }

    /** Joins the non-empty parts with " · ". */
    public static String join(String... parts) {
        StringBuilder text = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.trim().isEmpty()) continue;
            if (text.length() > 0) text.append(" · ");
            text.append(part.trim());
        }
        return text.toString();
    }
}
