package com.lostly.campus.feature.share;

import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.feature.home.ReportLabels;
import java.util.Locale;

/**
 * The plain text sent by the Share button: type, title, place, date and the download link, one per line.
 * Plain Java, so it runs in unit tests. It takes only these fields, never a whole report, so the contact fields,
 * the ownership question and the description cannot end up in a shared message. The title and a typed place are
 * sent as the user wrote them.
 */
public final class ReportShareText {
    public static final String DOWNLOAD_LINK = "https://github.com/Mohammed14-TAF/lostly/releases";

    private ReportShareText() { }

    /** A returned report is closed, so it is not shared. Any other status counts as open. */
    public static boolean canShare(String status) {
        return !"returned".equals(status);
    }

    /**
     * Builds the text; a missing title, place or date leaves its line out.
     *
     * @param type           "Lost item" or "Found item", already translated
     * @param placeFormat    "Place: %1$s", translated
     * @param dateFormat     "Date: %1$s", translated
     * @param downloadFormat "Download Lostly: %1$s", translated
     * @param location       the stored place: a CampusPlaces key, or the text the user typed
     * @param eventDate      the stored date, such as "2026-12-05"
     */
    public static String build(String type, String placeFormat, String dateFormat, String downloadFormat,
                               String title, String location, String eventDate, Locale locale) {
        StringBuilder text = new StringBuilder(type);
        addLine(text, "%1$s", title, locale);
        addLine(text, placeFormat, CampusPlaces.label(location, locale), locale);
        addLine(text, dateFormat, ReportLabels.date(eventDate, locale), locale);
        addLine(text, downloadFormat, DOWNLOAD_LINK, locale);
        return text.toString();
    }

    /** Adds the value on one line (line breaks and repeated spaces become one space), or nothing when it is blank. */
    private static void addLine(StringBuilder text, String format, String value, Locale locale) {
        String oneLine = value == null ? "" : value.replaceAll("\\s+", " ").trim();
        if (!oneLine.isEmpty()) text.append('\n').append(String.format(locale, format, oneLine));
    }
}
