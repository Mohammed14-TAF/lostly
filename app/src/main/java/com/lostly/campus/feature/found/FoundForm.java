package com.lostly.campus.feature.found;

import com.lostly.campus.data.Categories;
import com.lostly.campus.data.ClaimRepository;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.PhoneNumbers;
import com.lostly.campus.data.ReportOptions;
import java.time.LocalDate;
import java.util.List;

/**
 * Rules for the found-report form that do not need Android, so they run in unit tests.
 * Shared report rules stay in {@link ItemDraft}; this class only adds the form's own checks.
 */
public final class FoundForm {
    /** The team's shared list from data/Categories. The key is stored; show it with CategoryUi.label(key, locale). */
    public static final List<String> CATEGORIES = Categories.KEYS;

    /** Which input an error belongs to, so the screen can show it in the right place. */
    public enum Field { TITLE, DESCRIPTION, CATEGORY, LOCATION, DATE, OTHER }

    static final String UNKNOWN_CATEGORY = "Choose a category from the list.";
    static final String FUTURE_DATE = "The date cannot be in the future.";

    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    private FoundForm() { }

    /** Builds the draft for a found report. Nothing is checked yet; call {@link #validate}. */
    public static ItemDraft draft(String title, String description, String category, String location, String eventDate) {
        return new ItemDraft("found", title, description, category, location, eventDate);
    }

    /**
     * Runs the shared ItemDraft checks, then the form's own: the category must be one of the agreed
     * keys and the date cannot be after {@code today}. Throws IllegalArgumentException on the first problem.
     */
    public static void validate(ItemDraft draft, LocalDate today) {
        draft.validate();
        if (!CATEGORIES.contains(draft.category)) throw new IllegalArgumentException(UNKNOWN_CATEGORY);
        if (isFuture(draft.eventDate, today)) throw new IllegalArgumentException(FUTURE_DATE);
    }

    /** True when {@code isoDate} (YYYY-MM-DD) is a real date after {@code today}. */
    public static boolean isFuture(String isoDate, LocalDate today) {
        try {
            return LocalDate.parse(isoDate).isAfter(today);
        } catch (RuntimeException notADate) {
            return false;
        }
    }

    /** What is wrong with the optional secret question and answer. */
    public enum Secret { OK, QUESTION_MISSING, ANSWER_MISSING, TOO_LONG }

    /** Both may be left empty; otherwise both are needed, within the lengths the Firestore rules allow. */
    public static Secret checkSecret(String question, String answer) {
        String asked = question == null ? "" : question.trim();
        String correct = answer == null ? "" : answer.trim();
        if (asked.isEmpty()) return correct.isEmpty() ? Secret.OK : Secret.QUESTION_MISSING;
        if (correct.isEmpty()) return Secret.ANSWER_MISSING;
        return asked.length() > ClaimRepository.QUESTION_MAX || correct.length() > ClaimRepository.ANSWER_MAX
                ? Secret.TOO_LONG : Secret.OK;
    }

    /** What is wrong with the drop-off point fields. */
    public enum Dropoff { OK, PLACE_MISSING, PLACE_TOO_LONG, NOTE_TOO_LONG }

    /** For "I left it at a drop-off point": the place is required, the note optional, within the rules' lengths. */
    public static Dropoff checkDropoff(String place, String note) {
        String where = place == null ? "" : place.trim();
        String extra = note == null ? "" : note.trim();
        if (where.isEmpty()) return Dropoff.PLACE_MISSING;
        if (where.length() > ReportOptions.DROPOFF_PLACE_MAX) return Dropoff.PLACE_TOO_LONG;
        return extra.length() > ReportOptions.DROPOFF_NOTE_MAX ? Dropoff.NOTE_TOO_LONG : Dropoff.OK;
    }

    /** The optional WhatsApp number to store: null when left blank, otherwise PhoneNumbers' "+<digits>" form. */
    public static String whatsapp(String typed) {
        return typed == null || typed.trim().isEmpty() ? null : PhoneNumbers.normalize(typed);
    }

    /** True when something was typed in the WhatsApp field that is not a valid phone number. */
    public static boolean isWhatsappInvalid(String typed) {
        return typed != null && !typed.trim().isEmpty() && PhoneNumbers.normalize(typed) == null;
    }

    /** Maps an error from {@link #validate} to the input it belongs to. */
    public static Field fieldFor(IllegalArgumentException error) {
        String message = error.getMessage() == null ? "" : error.getMessage();
        if (message.startsWith("Title")) return Field.TITLE;
        if (message.startsWith("Description")) return Field.DESCRIPTION;
        if (message.startsWith("Category") || message.equals(UNKNOWN_CATEGORY)) return Field.CATEGORY;
        if (message.startsWith("Location")) return Field.LOCATION;
        if (message.equals("Use YYYY-MM-DD.") || message.equals("Choose a valid date.")
                || message.equals(FUTURE_DATE)) return Field.DATE;
        return Field.OTHER;
    }

    /**
     * MaterialDatePicker gives the chosen day as midnight UTC in milliseconds.
     * This turns it into YYYY-MM-DD without any time-zone shift.
     */
    public static String isoDateFromPickerMillis(long utcMillis) {
        return LocalDate.ofEpochDay(Math.floorDiv(utcMillis, DAY_MILLIS)).toString();
    }

    /** The opposite of {@link #isoDateFromPickerMillis}, used to open the picker on a date. */
    public static long pickerMillisFromIsoDate(String isoDate) {
        return LocalDate.parse(isoDate).toEpochDay() * DAY_MILLIS;
    }

    /** The last day the picker may offer: {@code today} in the phone's time zone, as picker millis. */
    public static long latestPickerMillis(LocalDate today) {
        return today.toEpochDay() * DAY_MILLIS;
    }
}
