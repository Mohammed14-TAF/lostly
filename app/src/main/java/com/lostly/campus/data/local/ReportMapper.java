package com.lostly.campus.data.local;

import androidx.annotation.Nullable;
import java.util.Map;

/**
 * Turns the fields of one Firestore report into a row of the local "reports" table.
 * Plain Java (no Firebase classes), so it is unit-tested. contactEmail is never copied.
 */
public final class ReportMapper {
    private ReportMapper() { }

    /**
     * @param id              the Firestore document id
     * @param data            the document's fields, as {@code DocumentSnapshot.getData()} returns them
     * @param createdAtMillis the server time in milliseconds, or null while Firestore has not filled it in
     * @return the row, or null when a field the app relies on is missing or malformed (such a report is skipped)
     */
    @Nullable
    public static ReportEntity from(@Nullable String id, @Nullable Map<String, Object> data,
                                    @Nullable Long createdAtMillis) {
        if (id == null || id.isEmpty() || data == null) return null;
        String ownerId = text(data, "ownerId");
        String type = text(data, "type");
        String title = text(data, "title");
        String location = text(data, "location");
        String eventDate = text(data, "eventDate");
        if (ownerId == null || title == null || location == null || eventDate == null) return null;
        if (!"lost".equals(type) && !"found".equals(type)) return null;
        if (!eventDate.matches("\\d{4}-\\d{2}-\\d{2}")) return null;

        String description = text(data, "description");
        String status = "returned".equals(text(data, "status")) ? "returned" : "open";
        return new ReportEntity(id, ownerId, type, title, description == null ? "" : description,
                CategorySeed.safeKey(text(data, "category")), location, eventDate, status, createdAtMillis);
    }

    @Nullable
    private static String text(Map<String, Object> data, String field) {
        Object value = data.get(field);
        if (!(value instanceof String)) return null;
        String trimmed = ((String) value).trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
