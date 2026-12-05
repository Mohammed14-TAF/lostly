package com.lostly.campus.feature.lost;

import org.junit.Test;
import java.time.LocalDate;
import java.util.Locale;
import java.util.TimeZone;
import static org.junit.Assert.*;

public class LostDatesTest {
    private static final long DAY = 24L * 60 * 60 * 1000;

    @Test public void convertsPickerMidnightToStoredDate() {
        assertEquals("1970-01-01", LostDates.fromPickerSelection(0L));
        assertEquals("1970-01-02", LostDates.fromPickerSelection(DAY));
    }

    @Test public void ignoresThePhoneTimeZone() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));
            long selection = LostDates.toPickerSelection("2026-12-06");
            assertEquals("2026-12-06", LostDates.fromPickerSelection(selection));
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Riyadh"));
            assertEquals("2026-12-06", LostDates.fromPickerSelection(selection));
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test public void roundTripsLeapDay() {
        assertEquals("2024-02-29", LostDates.fromPickerSelection(LostDates.toPickerSelection("2024-02-29")));
    }

    @Test public void parsesOnlyRealStoredDates() {
        assertEquals(LocalDate.of(2026, 12, 6), LostDates.parse("2026-12-06"));
        assertNull(LostDates.parse(null));
        assertNull(LostDates.parse(""));
        assertNull(LostDates.parse("6/12/2026"));
        assertNull(LostDates.parse("2025-02-29"));
        assertNull(LostDates.parse("2026-13-01"));
    }

    @Test(expected = IllegalArgumentException.class) public void rejectsBadDateForPicker() {
        LostDates.toPickerSelection("not a date");
    }

    @Test public void displaysFriendlyDateAndKeepsUnreadableText() {
        assertEquals("Dec 6, 2026", LostDates.display("2026-12-06", Locale.US));
        assertEquals("oops", LostDates.display("oops", Locale.US));
    }
}
