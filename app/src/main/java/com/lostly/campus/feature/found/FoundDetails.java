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

    /** What the WhatsApp part of the contact section shows. */
    enum Whatsapp {
        /** Nothing: no number, my report without one, a drop-off, or a returned report. */
        NONE,
        /** Someone else's report with a number: a "WhatsApp" button. */
        CONTACT,
        /** My report with a number: "Stop sharing my WhatsApp". */
        OWN_SHARED
    }

    static final String WHATSAPP_LINK = "https://wa.me/";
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
        boolean mine = isMine(ownerId, myUid);
        if (mine) return shared ? Contact.OWN_SHARED : Contact.OWN_NOT_SHARED;
        return shared ? Contact.CONTACT : Contact.NONE;
    }

    /**
     * Picks the WhatsApp state. {@code contactShown} comes from {@link #showsContact} (kept, not returned); a blank
     * number counts as not shared; the report is mine only when {@code myUid} is known and equals {@code ownerId}.
     */
    static Whatsapp whatsapp(String ownerId, String number, String myUid, boolean contactShown) {
        if (!contactShown || clean(number).isEmpty()) return Whatsapp.NONE;
        boolean mine = isMine(ownerId, myUid);
        return mine ? Whatsapp.OWN_SHARED : Whatsapp.CONTACT;
    }

    /** "The finder didn't share contact details" only when there is neither an email nor a WhatsApp button. */
    static boolean saysNoContact(Contact contact, Whatsapp whatsapp) {
        return contact == Contact.NONE && whatsapp == Whatsapp.NONE;
    }

    /** My own report, still open: I may mark it returned. */
    static boolean canMarkReturned(String ownerId, String status, String myUid) {
        return isMine(ownerId, myUid) && !"returned".equals(clean(status));
    }

    /** My own report without a secret question: I may delete it (the Firestore rules say the same). */
    static boolean canDelete(String ownerId, String question, String myUid) {
        return isMine(ownerId, myUid) && clean(question).isEmpty();
    }

    private static boolean isMine(String ownerId, String myUid) {
        return !clean(myUid).isEmpty() && myUid.equals(ownerId);
    }

    /** The wa.me chat link for a stored number: "+905321234567" becomes "https://wa.me/905321234567". */
    static String whatsappLink(String number) {
        return WHATSAPP_LINK + clean(number).replaceAll("[^0-9]", "");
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
