package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.Locale;

/**
 * Converts between the date picker, the stored report date ({@code YYYY-MM-DD}) and the text shown on screen.
 *
 * MaterialDatePicker gives the chosen day as milliseconds at midnight UTC, so we always convert with UTC.
 * Using the phone's time zone instead could move the date by one day.
 */
final class LostDates {
    private LostDates() { }

    /** Picker selection (UTC midnight, in milliseconds) to a stored date such as "2026-12-06". */
    @NonNull
    static String fromPickerSelection(long utcMillis) {
        return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }

    /** Stored date to a picker selection, so the picker opens on the day already chosen. */
    static long toPickerSelection(@NonNull String storedDate) {
        LocalDate date = parse(storedDate);
        if (date == null) throw new IllegalArgumentException("Not a stored date: " + storedDate);
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    /** The date, or null when the text is empty, badly formatted or not a real calendar day. */
    @Nullable
    static LocalDate parse(@Nullable String storedDate) {
        if (storedDate == null || !storedDate.matches("\\d{4}-\\d{2}-\\d{2}")) return null;
        try {
            return LocalDate.parse(storedDate);
        } catch (DateTimeParseException error) {
            return null;
        }
    }

    /** Friendly text for the screen, e.g. "Dec 6, 2026". Falls back to the stored text if it cannot be read. */
    @NonNull
    static String display(@NonNull String storedDate, @NonNull Locale locale) {
        LocalDate date = parse(storedDate);
        if (date == null) return storedDate;
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date);
    }
}
