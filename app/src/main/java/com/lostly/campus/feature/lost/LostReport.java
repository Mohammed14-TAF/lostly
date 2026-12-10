package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.lostly.campus.feature.home.ReportLabels;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * One report as the Lost list shows it. Built from a Firestore document's fields (a plain Map),
 * so it runs in unit tests without Android or Firebase. Missing or non-text fields become null.
 */
public final class LostReport {
    @NonNull public final String id;
    @Nullable public final String type;
    @Nullable public final String title;
    @Nullable public final String description;
    @Nullable public final String category;
    @Nullable public final String location;
    @Nullable public final String eventDate;

    LostReport(@NonNull String id, @Nullable String type, @Nullable String title, @Nullable String description,
               @Nullable String category, @Nullable String location, @Nullable String eventDate) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.description = description;
        this.category = category;
        this.location = location;
        this.eventDate = eventDate;
    }

    /** {@code id} is the Firestore document ID; {@code fields} is the document's data (may be null). */
    @NonNull
    public static LostReport from(@NonNull String id, @Nullable Map<String, Object> fields) {
        return new LostReport(id,
                text(fields, "type"),
                text(fields, "title"),
                text(fields, "description"),
                text(fields, "category"),
                text(fields, "location"),
                text(fields, "eventDate"));
    }

    /**
     * Keeps only lost reports, in the same order. ItemRepository.latest() returns lost and found
     * reports together (at most 50), so the list can show fewer than 50.
     */
    @NonNull
    public static List<LostReport> onlyLost(@Nullable List<LostReport> reports) {
        if (reports == null) return Collections.emptyList();
        List<LostReport> lost = new ArrayList<>();
        for (LostReport report : reports) {
            if (report != null && "lost".equals(report.type)) lost.add(report);
        }
        return lost;
    }

    /** The details line of a card: "Bags · Library · 5 Dec 2026". Empty parts are left out. */
    @NonNull
    public String details(@NonNull Locale locale) {
        return ReportLabels.join(ReportLabels.category(category), location, ReportLabels.date(eventDate, locale));
    }

    @Nullable
    private static String text(@Nullable Map<String, Object> fields, String key) {
        if (fields == null) return null;
        Object value = fields.get(key);
        return value instanceof String ? (String) value : null;
    }

    /** Same values (used by the list to redraw only the cards that changed). */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof LostReport)) return false;
        LostReport that = (LostReport) other;
        return id.equals(that.id)
                && Objects.equals(type, that.type)
                && Objects.equals(title, that.title)
                && Objects.equals(description, that.description)
                && Objects.equals(category, that.category)
                && Objects.equals(location, that.location)
                && Objects.equals(eventDate, that.eventDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, title, description, category, location, eventDate);
    }
}
