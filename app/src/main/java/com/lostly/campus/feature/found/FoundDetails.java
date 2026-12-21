package com.lostly.campus.feature.found;

import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.ReportOptions;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.ui.CategoryUi;
import java.util.Locale;

/**
 * What the item details sheet shows, worked out without Android so it runs in unit tests.
 * Every text is trimmed; an empty text means "hide that line".
 */
final class FoundDetails {
    /** What the contact part of the sheet shows. */
    enum Contact {
        /** Someone else's report with a shared email: show it and a "Contact by email" button. */
        CONTACT,
        /** Someone else's report without a shared email. */
        NONE,
        /** My report and my email is shared: offer "Stop sharing my email". */
        OWN_SHARED,
        /** My report and my email is not shared: offer "Share my email". */
        OWN_NOT_SHARED
    }

    static final String MAIL_SUBJECT_PREFIX = "Lostly: ";
    static final String MAIL_SUBJECT_NO_TITLE = "Lostly: found item";

    final String title;
    final String category;
    final String location;
    /** The formatted date only; the screen adds "Found on". */
    final String date;
    final String description;
    final boolean returned;
    /** True when the finder left it at a drop-off point; older reports without "handover" count as kept. */
    final boolean dropoff;
    /** The drop-off point's name in the given language; empty unless {@link #dropoff}. */
    final String dropoffPlace;
    /** The finder's note about the drop-off point; empty unless {@link #dropoff}. */
    final String dropoffNote;

    private FoundDetails(FoundList.Report report, Locale locale) {
        title = clean(report.title);
        category = clean(CategoryUi.label(report.category, locale));
        location = clean(CampusPlaces.label(report.location, locale));
        date = clean(ReportLabels.date(clean(report.eventDate), locale));
        description = clean(report.description);
        returned = FoundList.isReturned(report);
        dropoff = ReportOptions.DROPOFF.equals(clean(report.handover));
        dropoffPlace = dropoff ? clean(CampusPlaces.label(clean(report.dropoffPlace), locale)) : "";
        dropoffNote = dropoff ? clean(report.dropoffNote) : "";
    }

    static FoundDetails of(FoundList.Report report, Locale locale) {
        return new FoundDetails(report, locale);
    }

    /**
     * Whether the contact part (the shared email, or Share / Stop sharing) is shown: only while the finder keeps the
     * item and it is not returned. A returned report shows no contact details at all.
     */
    static boolean showsContact(boolean returned, boolean dropoff) {
        return !returned && !dropoff;
    }

    /**
     * Picks the contact state. The report is mine only when {@code myUid} is known and equals
     * {@code ownerId}; a blank {@code contactEmail} counts as not shared.
     */
    static Contact contact(String ownerId, String contactEmail, String myUid) {
        boolean shared = !clean(contactEmail).isEmpty();
        boolean mine = !clean(myUid).isEmpty() && myUid.equals(ownerId);
        if (mine) return shared ? Contact.OWN_SHARED : Contact.OWN_NOT_SHARED;
        return shared ? Contact.CONTACT : Contact.NONE;
    }

    /** "Lostly: <title>" on one line (line breaks and repeated spaces become one space). */
    static String mailSubject(String title) {
        String oneLine = clean(title).replaceAll("\\s+", " ");
        return oneLine.isEmpty() ? MAIL_SUBJECT_NO_TITLE : MAIL_SUBJECT_PREFIX + oneLine;
    }

    static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
