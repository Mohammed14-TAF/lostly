package com.lostly.campus.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class ReportMapperTest {
    private static Map<String, Object> report() {
        Map<String, Object> data = new HashMap<>();
        data.put("ownerId", "alice");
        data.put("type", "lost");
        data.put("title", "Black wallet");
        data.put("description", "Leather, with a student card");
        data.put("category", "wallet");
        data.put("location", "Library");
        data.put("eventDate", "2026-12-14");
        data.put("status", "open");
        return data;
    }

    @Test public void copiesEveryField() {
        ReportEntity row = ReportMapper.from("doc1", report(), 1_765_000_000_000L);
        assertNotNull(row);
        assertEquals("doc1", row.id);
        assertEquals("alice", row.ownerId);
        assertEquals("lost", row.type);
        assertEquals("Black wallet", row.title);
        assertEquals("Leather, with a student card", row.description);
        assertEquals("wallet", row.categoryKey);
        assertEquals("Library", row.location);
        assertEquals("2026-12-14", row.eventDate);
        assertEquals("open", row.status);
        assertEquals(Long.valueOf(1_765_000_000_000L), row.createdAt);
    }

    @Test public void serverTimeMayStillBeMissing() {
        assertNull(ReportMapper.from("doc1", report(), null).createdAt);
    }

    @Test public void contactEmailIsNeverCopied() {
        Map<String, Object> data = report();
        data.put("contactEmail", "alice@example.com");
        ReportEntity row = ReportMapper.from("doc1", data, null);
        assertNotNull(row);
        for (java.lang.reflect.Field field : ReportEntity.class.getFields()) {
            try {
                assertEquals(false, "alice@example.com".equals(field.get(row)));
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
        }
    }

    @Test public void unknownCategoryBecomesOther() {
        Map<String, Object> data = report();
        data.put("category", "phones");
        assertEquals("other", ReportMapper.from("doc1", data, null).categoryKey);
        data.remove("category");
        assertEquals("other", ReportMapper.from("doc1", data, null).categoryKey);
    }

    @Test public void statusIsOpenUnlessReturned() {
        Map<String, Object> data = report();
        data.put("status", "returned");
        assertEquals("returned", ReportMapper.from("doc1", data, null).status);
        data.put("status", "weird");
        assertEquals("open", ReportMapper.from("doc1", data, null).status);
    }

    @Test public void textIsTrimmedAndMissingDescriptionIsEmpty() {
        Map<String, Object> data = report();
        data.put("title", "  Keys  ");
        data.remove("description");
        ReportEntity row = ReportMapper.from("doc1", data, null);
        assertEquals("Keys", row.title);
        assertEquals("", row.description);
    }

    @Test public void brokenReportsAreSkipped() {
        assertNull(ReportMapper.from(null, report(), null));
        assertNull(ReportMapper.from("", report(), null));
        assertNull(ReportMapper.from("doc1", null, null));
        String[] required = {"ownerId", "title", "location", "eventDate", "type"};
        for (String field : required) {
            Map<String, Object> data = report();
            data.remove(field);
            assertNull(field, ReportMapper.from("doc1", data, null));
        }
        Map<String, Object> wrongType = report();
        wrongType.put("type", "stolen");
        assertNull(ReportMapper.from("doc1", wrongType, null));
        Map<String, Object> badDate = report();
        badDate.put("eventDate", "yesterday");
        assertNull(ReportMapper.from("doc1", badDate, null));
        Map<String, Object> notText = report();
        notText.put("title", 42);
        assertNull(ReportMapper.from("doc1", notText, null));
        Map<String, Object> blank = report();
        blank.put("location", "   ");
        assertNull(ReportMapper.from("doc1", blank, null));
    }
}
