package com.lostly.campus.feature.home;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns stored report fields into short display text. Plain Java, so it runs in unit tests. */
public final class ReportLabels {
    /** First strong isolate and pop directional isolate: keep one part's words and numbers together. */
    static final String FSI = "\u2068";
    static final String PDI = "\u2069";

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

    /**
     * Joins the non-empty parts with " · ". When the parts mix right-to-left and left-to-right letters
     * (an English place in Arabic text, or an Arabic place in English text), each part is wrapped in a
     * Unicode isolate (FSI ... PDI). Otherwise "Library · 5 ديسمبر" shows the day next to "Library"
     * and the parts out of order. Text in one direction only is returned without isolates.
     */
    public static String join(String... parts) {
        List<String> kept = new ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.trim().isEmpty()) kept.add(part.trim());
        }
        boolean isolate = mixesDirections(kept);
        StringBuilder text = new StringBuilder();
        for (String part : kept) {
            if (text.length() > 0) text.append(" · ");
            text.append(isolate ? FSI + part + PDI : part);
        }
        return text.toString();
    }

    private static boolean mixesDirections(List<String> parts) {
        boolean leftToRight = false;
        boolean rightToLeft = false;
        for (String part : parts) {
            for (int i = 0; i < part.length(); i++) {
                byte direction = Character.getDirectionality(part.charAt(i));
                if (direction == Character.DIRECTIONALITY_LEFT_TO_RIGHT) leftToRight = true;
                else if (direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT
                        || direction == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) rightToLeft = true;
            }
        }
        return leftToRight && rightToLeft;
    }
}
