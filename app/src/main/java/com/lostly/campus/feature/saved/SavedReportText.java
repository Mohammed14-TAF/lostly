package com.lostly.campus.feature.saved;

import java.util.Locale;

/** Text rules for saved reports, in plain Java so they run in unit tests: category language and note cleaning. */
public final class SavedReportText {
    /** The longest note a student can keep. */
    public static final int MAX_NOTE_LENGTH = 200;

    private SavedReportText() { }

    /** Turkish gives {@code nameTr}, Arabic {@code nameAr}, any other language {@code nameEn}. */
    public static String categoryName(Locale locale, String nameEn, String nameTr, String nameAr) {
        String language = locale == null ? "" : locale.getLanguage();
        if ("tr".equals(language)) return nameTr;
        if ("ar".equals(language)) return nameAr;
        return nameEn;
    }

    /** Trims the note, turns an empty one into null and cuts it to {@link #MAX_NOTE_LENGTH} characters. */
    public static String cleanNote(String note) {
        if (note == null) return null;
        String text = note.trim();
        if (text.length() > MAX_NOTE_LENGTH) {
            int end = MAX_NOTE_LENGTH;
            // Do not cut an emoji or other surrogate pair in half.
            if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
            text = text.substring(0, end).trim();
        }
        return text.isEmpty() ? null : text;
    }
}
