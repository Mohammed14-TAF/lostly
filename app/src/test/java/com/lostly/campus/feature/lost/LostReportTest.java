package com.lostly.campus.feature.lost;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.data.Categories;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.Test;

public class LostReportTest {
    private static Map<String, Object> fields(String type) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", type);
        fields.put("title", "Blue backpack");
        fields.put("description", "Has a sticker on the front");
        fields.put("category", "bags");
        fields.put("location", "Library");
        fields.put("eventDate", "2026-12-05");
        fields.put("status", "open");
        fields.put("ownerId", "user-a");
        return fields;
    }

    private static LostReport report(String id, String type) {
        return LostReport.from(id, fields(type));
    }

    @Test
    public void from_readsEveryShownField() {
        LostReport report = report("doc-1", "lost");

        assertEquals("doc-1", report.id);
        assertEquals("user-a", report.ownerId);
        assertEquals("lost", report.type);
        assertEquals("Blue backpack", report.title);
        assertEquals("Has a sticker on the front", report.description);
        assertEquals("bags", report.category);
        assertEquals("Library", report.location);
        assertEquals("2026-12-05", report.eventDate);
        assertEquals("open", report.status);
    }

    @Test
    public void from_missingFieldsBecomeNull() {
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", "lost");

        LostReport report = LostReport.from("doc-1", fields);

        assertEquals("lost", report.type);
        assertNull(report.ownerId);
        assertNull(report.title);
        assertNull(report.description);
        assertNull(report.category);
        assertNull(report.location);
        assertNull(report.eventDate);
        assertNull(report.status);
    }

    @Test
    public void from_nonTextFieldsBecomeNull() {
        Map<String, Object> fields = fields("lost");
        fields.put("title", 42L);
        fields.put("eventDate", new Object());

        LostReport report = LostReport.from("doc-1", fields);

        assertNull(report.title);
        assertNull(report.eventDate);
        assertEquals("bags", report.category);
    }

    @Test
    public void from_nullFieldsGivesAnEmptyReport() {
        LostReport report = LostReport.from("doc-1", null);

        assertEquals("doc-1", report.id);
        assertNull(report.type);
        assertNull(report.title);
    }

    @Test
    public void onlyLost_keepsLostReportsInOrder() {
        List<LostReport> all = Arrays.asList(
                report("a", "lost"),
                report("b", "found"),
                report("c", "lost"),
                report("d", "found"));

        List<LostReport> lost = LostReport.onlyLost(all);

        assertEquals(2, lost.size());
        assertEquals("a", lost.get(0).id);
        assertEquals("c", lost.get(1).id);
    }

    @Test
    public void onlyLost_skipsMissingOrUnknownTypes() {
        List<LostReport> all = Arrays.asList(
                report("a", null),
                report("b", "Lost"),
                null,
                report("c", "lost"));

        List<LostReport> lost = LostReport.onlyLost(all);

        assertEquals(1, lost.size());
        assertEquals("c", lost.get(0).id);
    }

    @Test
    public void onlyLost_emptyWhenNothingIsLost() {
        assertTrue(LostReport.onlyLost(Arrays.asList(report("a", "found"))).isEmpty());
        assertTrue(LostReport.onlyLost(Arrays.asList()).isEmpty());
        assertTrue(LostReport.onlyLost(null).isEmpty());
    }

    private static LostReport reportWith(String key, Object value) {
        Map<String, Object> fields = fields("lost");
        fields.put(key, value);
        return LostReport.from("a", fields);
    }

    @Test
    public void isOwnedBy_onlyTheUserWhoPostedIt() {
        LostReport report = report("a", "lost"); // posted by user-a

        assertTrue(report.isOwnedBy("user-a"));
        assertFalse(report.isOwnedBy("user-b"));
    }

    @Test
    public void isOwnedBy_needsTheExactUid() {
        LostReport report = report("a", "lost");

        assertFalse(report.isOwnedBy("USER-A"));
        assertFalse(report.isOwnedBy(" user-a "));
        assertFalse(report.isOwnedBy("user"));
        assertFalse(report.isOwnedBy("user-a1"));
    }

    @Test
    public void isOwnedBy_nobodyWhenSignedOut() {
        assertFalse(report("a", "lost").isOwnedBy(null));
        assertFalse(report("a", "lost").isOwnedBy(""));
    }

    @Test
    public void isOwnedBy_nobodyWhenTheOwnerIsMissing() {
        LostReport noFields = LostReport.from("a", null);
        assertFalse(noFields.isOwnedBy("user-a"));
        assertFalse(noFields.isOwnedBy(null)); // a missing owner and a missing user must not match
        assertFalse(noFields.isOwnedBy(""));

        assertFalse(reportWith("ownerId", "").isOwnedBy(""));
        assertFalse(reportWith("ownerId", 42L).isOwnedBy("42"));
    }

    @Test
    public void isReturned_onlyForTheReturnedStatus() {
        assertTrue(reportWith("status", "returned").isReturned());
        assertFalse(reportWith("status", "open").isReturned());
    }

    @Test
    public void isReturned_falseForMissingOrUnknownStatus() {
        assertFalse(reportWith("status", null).isReturned());
        assertFalse(reportWith("status", "").isReturned());
        assertFalse(reportWith("status", "Returned").isReturned()); // same exact match as the Found list
        assertFalse(reportWith("status", " returned ").isReturned());
        assertFalse(reportWith("status", true).isReturned());
        assertFalse(LostReport.from("a", null).isReturned());
    }

    @Test
    public void canBeChangedBy_theOwnerWhileOpen() {
        LostReport open = reportWith("status", "open"); // posted by user-a

        assertTrue(open.canBeChangedBy("user-a"));
        assertFalse(open.canBeChangedBy("user-b"));
        assertFalse(open.canBeChangedBy(null));
    }

    @Test
    public void canBeChangedBy_nobodyOnceReturned() {
        LostReport returned = reportWith("status", "returned");

        assertFalse(returned.canBeChangedBy("user-a"));
        assertFalse(returned.canBeChangedBy("user-b"));
        assertFalse(returned.canBeChangedBy(null));
        assertTrue(returned.isOwnedBy("user-a")); // the owner can still delete it
    }

    @Test
    public void equals_markingReturnedRedrawsTheCard() {
        assertNotEquals(reportWith("status", "open"), reportWith("status", "returned"));
    }

    @Test
    public void editableCategory_keepsSharedKeys() {
        for (String key : Categories.KEYS) {
            assertEquals(key, reportWith("category", key).editableCategory());
        }
    }

    @Test
    public void editableCategory_emptyWhenTheOwnerMustChooseAgain() {
        assertEquals("", reportWith("category", "Phone").editableCategory());
        assertEquals("", reportWith("category", "").editableCategory());
        assertEquals("", reportWith("category", null).editableCategory());
    }

    @Test
    public void editableDate_keepsRealDates() {
        assertEquals("2026-12-05", report("a", "lost").editableDate());
        assertEquals("2024-02-29", reportWith("eventDate", "2024-02-29").editableDate());
    }

    @Test
    public void editableDate_emptyWhenThePickerCouldNotOpenOnIt() {
        assertEquals("", reportWith("eventDate", "2026-02-30").editableDate()); // the rules only check the format
        assertEquals("", reportWith("eventDate", "05/12/2026").editableDate());
        assertEquals("", reportWith("eventDate", "").editableDate());
        assertEquals("", reportWith("eventDate", null).editableDate());
    }

    @Test
    public void details_joinsCategoryLocationAndDate() {
        assertEquals("Bags · Library · 5 Dec 2026", report("a", "lost").details(Locale.ENGLISH));
    }

    @Test
    public void details_leavesOutMissingParts() {
        Map<String, Object> fields = fields("lost");
        fields.remove("location");

        assertEquals("Bags · 5 Dec 2026", LostReport.from("a", fields).details(Locale.ENGLISH));
        assertEquals("", LostReport.from("b", null).details(Locale.ENGLISH));
    }

    @Test
    public void equals_sameValuesAreEqual() {
        LostReport first = report("a", "lost");
        LostReport second = report("a", "lost");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    public void equals_anyChangedFieldIsNotEqual() {
        LostReport original = report("a", "lost");
        String[] keys = {"ownerId", "type", "title", "description", "category", "location", "eventDate", "status",
                "contactEmail", "contactWhatsapp"};
        for (String key : keys) {
            Map<String, Object> changed = fields("lost");
            changed.put(key, "changed");
            assertNotEquals(key, original, LostReport.from("a", changed));
        }
        assertNotEquals(original, report("b", "lost"));
    }
}
