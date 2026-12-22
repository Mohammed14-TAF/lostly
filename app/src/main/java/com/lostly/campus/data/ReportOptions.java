package com.lostly.campus.data;

import java.util.HashMap;
import java.util.Map;

/**
 * The optional extras of a new report: email sharing, a WhatsApp number, the secret ownership question and, on
 * found reports only, how the owner gets the item back. Plain Java, so it runs in unit tests. Text is trimmed; empty text is left out.
 */
public final class ReportOptions {
    /** The finder keeps the item and is contacted directly. Never stored: a report without "handover" means this. */
    public static final String KEEP = "keep";
    /** The finder left the item at a drop-off point (dropoffPlace, optional dropoffNote). */
    public static final String DROPOFF = "dropoff";
    public static final int DROPOFF_PLACE_MAX = 120;
    public static final int DROPOFF_NOTE_MAX = 150;

    public final boolean shareEmail;
    /** Already normalized by PhoneNumbers ("+905321234567"); "" when not shared. Stored as contactWhatsapp. */
    public final String whatsapp;
    public final String question;
    public final String answer;
    /** {@link #KEEP}, {@link #DROPOFF} or "" (not chosen, same as keep). Only a drop-off is stored. */
    public final String handover;
    public final String dropoffPlace;
    public final String dropoffNote;

    public ReportOptions(boolean shareEmail, String whatsapp, String question, String answer,
                         String handover, String dropoffPlace, String dropoffNote) {
        this.shareEmail = shareEmail;
        this.whatsapp = clean(whatsapp);
        this.question = clean(question);
        this.answer = clean(answer);
        this.handover = clean(handover);
        this.dropoffPlace = clean(dropoffPlace);
        this.dropoffNote = clean(dropoffNote);
    }

    /** Only the email choice: no question, no handover. */
    public static ReportOptions email(boolean shareEmail) {
        return new ReportOptions(shareEmail, null, null, null, null, null, null);
    }

    /** True when a question is set; then the answer is stored apart, where only the finder can read it. */
    public boolean hasQuestion() { return !question.isEmpty(); }

    public boolean hasWhatsapp() { return !whatsapp.isEmpty(); }

    public boolean isDropoff() { return DROPOFF.equals(handover); }

    /**
     * The handover fields to store on a report of {@code type}: none for "keep" or no choice (missing means keep);
     * for a drop-off, handover, the place and, when given, the note. Throws IllegalArgumentException when they do
     * not fit the Firestore rules.
     */
    public Map<String, Object> handoverFields(String type) {
        Map<String, Object> fields = new HashMap<>();
        if (handover.isEmpty() || KEEP.equals(handover)) return fields;
        if (!isDropoff()) throw new IllegalArgumentException("Unknown handover.");
        if (!"found".equals(type)) throw new IllegalArgumentException("Only found reports have a handover.");
        fields.put("handover", handover);
        if (dropoffPlace.isEmpty() || dropoffPlace.length() > DROPOFF_PLACE_MAX) {
            throw new IllegalArgumentException("Drop-off place has an invalid length.");
        }
        if (dropoffNote.length() > DROPOFF_NOTE_MAX) throw new IllegalArgumentException("Drop-off note is too long.");
        fields.put("dropoffPlace", dropoffPlace);
        if (!dropoffNote.isEmpty()) fields.put("dropoffNote", dropoffNote);
        return fields;
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
}
