package com.lostly.campus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import org.junit.Test;

/** Checks the handover fields ReportOptions stores, against the limits in firestore.rules. */
public class ReportOptionsTest {
    private static ReportOptions handover(String handover, String place, String note) {
        return new ReportOptions(false, null, null, null, handover, place, note);
    }

    @Test public void noHandoverStoresNothing() {
        assertTrue(ReportOptions.email(true).handoverFields("found").isEmpty());
        assertTrue(handover(null, null, null).handoverFields("lost").isEmpty());
        assertTrue(handover("  ", "library", "note").handoverFields("found").isEmpty());
    }

    @Test public void keepStoresNothing() {
        assertTrue(handover("keep", "library", "At the desk").handoverFields("found").isEmpty());
        assertTrue(handover(" keep ", null, null).handoverFields("found").isEmpty());
        assertTrue(handover("keep", null, null).handoverFields("lost").isEmpty());
    }

    @Test public void dropoffStoresTrimmedPlaceAndNote() {
        Map<String, Object> fields = handover(" dropoff ", "  Kütüphane girişi ", " Ask at the desk ").handoverFields("found");
        assertEquals("dropoff", fields.get("handover"));
        assertEquals("Kütüphane girişi", fields.get("dropoffPlace"));
        assertEquals("Ask at the desk", fields.get("dropoffNote"));
    }

    @Test public void blankNoteIsLeftOut() {
        Map<String, Object> fields = handover("dropoff", "library", "   ").handoverFields("found");
        assertFalse(fields.containsKey("dropoffNote"));
        assertEquals(2, fields.size());
    }

    @Test public void dropoffNeedsAPlace() {
        assertThrows(IllegalArgumentException.class, () -> handover("dropoff", null, "note").handoverFields("found"));
        assertThrows(IllegalArgumentException.class, () -> handover("dropoff", "  ", null).handoverFields("found"));
    }

    @Test public void placeAndNoteLimits() {
        String place = "a".repeat(ReportOptions.DROPOFF_PLACE_MAX);
        String note = "ş".repeat(ReportOptions.DROPOFF_NOTE_MAX);
        assertEquals(3, handover("dropoff", place, note).handoverFields("found").size());
        assertThrows(IllegalArgumentException.class,
                () -> handover("dropoff", place + "a", null).handoverFields("found"));
        assertThrows(IllegalArgumentException.class,
                () -> handover("dropoff", "library", note + "ş").handoverFields("found"));
    }

    @Test public void dropoffOnlyOnFoundReports() {
        assertThrows(IllegalArgumentException.class, () -> handover("dropoff", "library", null).handoverFields("lost"));
    }

    @Test public void unknownHandoverIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> handover("mailbox", "library", null).handoverFields("found"));
    }

    @Test public void questionIsTrimmedAndBlankMeansNone() {
        ReportOptions options = new ReportOptions(true, null, "  Which sticker? ", " A star ", null, null, null);
        assertTrue(options.hasQuestion());
        assertEquals("Which sticker?", options.question);
        assertEquals("A star", options.answer);
        assertTrue(options.shareEmail);
        assertFalse(new ReportOptions(false, null, "   ", null, null, null, null).hasQuestion());
        assertFalse(ReportOptions.email(false).hasQuestion());
    }

    @Test public void whatsappIsTrimmedAndBlankMeansNone() {
        assertEquals("+905321234567", new ReportOptions(false, " +905321234567 ", null, null, null, null, null).whatsapp);
        assertTrue(new ReportOptions(false, "+905321234567", null, null, null, null, null).hasWhatsapp());
        assertFalse(new ReportOptions(false, "   ", null, null, null, null, null).hasWhatsapp());
        assertFalse(ReportOptions.email(true).hasWhatsapp());
    }
}
