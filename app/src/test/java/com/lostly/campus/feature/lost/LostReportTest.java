package com.lostly.campus.feature.lost;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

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
        assertEquals("lost", report.type);
        assertEquals("Blue backpack", report.title);
        assertEquals("Has a sticker on the front", report.description);
        assertEquals("bags", report.category);
        assertEquals("Library", report.location);
        assertEquals("2026-12-05", report.eventDate);
    }

    @Test
    public void from_missingFieldsBecomeNull() {
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", "lost");

        LostReport report = LostReport.from("doc-1", fields);

        assertEquals("lost", report.type);
        assertNull(report.title);
        assertNull(report.description);
        assertNull(report.category);
        assertNull(report.location);
        assertNull(report.eventDate);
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
        String[] keys = {"type", "title", "description", "category", "location", "eventDate"};
        for (String key : keys) {
            Map<String, Object> changed = fields("lost");
            changed.put(key, "changed");
            assertNotEquals(key, original, LostReport.from("a", changed));
        }
        assertNotEquals(original, report("b", "lost"));
    }
}
