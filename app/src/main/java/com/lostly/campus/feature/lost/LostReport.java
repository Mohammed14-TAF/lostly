package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.Categories;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.ui.CategoryUi;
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
    /** Firebase UID of the student who posted the report. */
    @Nullable public final String ownerId;
    @Nullable public final String type;
    @Nullable public final String title;
    @Nullable public final String description;
    @Nullable public final String category;
    @Nullable public final String location;
    @Nullable public final String eventDate;
    /** "open" or "returned". */
    @Nullable public final String status;
    /** The owner's verified email, only when they chose to share it (removed when the report is returned). */
    @Nullable public final String contactEmail;
    /** The owner's WhatsApp number, "+905321234567", only when they shared one (removed when returned). */
    @Nullable public final String contactWhatsapp;

    LostReport(@NonNull String id, @Nullable String ownerId, @Nullable String type, @Nullable String title,
               @Nullable String description, @Nullable String category, @Nullable String location,
               @Nullable String eventDate, @Nullable String status, @Nullable String contactEmail,
               @Nullable String contactWhatsapp) {
        this.id = id;
        this.ownerId = ownerId;
        this.type = type;
        this.title = title;
        this.description = description;
        this.category = category;
        this.location = location;
        this.eventDate = eventDate;
        this.status = status;
        this.contactEmail = contactEmail;
        this.contactWhatsapp = contactWhatsapp;
    }

    /** {@code id} is the Firestore document ID; {@code fields} is the document's data (may be null). */
    @NonNull
    public static LostReport from(@NonNull String id, @Nullable Map<String, Object> fields) {
        return new LostReport(id,
                text(fields, "ownerId"),
                text(fields, "type"),
                text(fields, "title"),
                text(fields, "description"),
                text(fields, "category"),
                text(fields, "location"),
                text(fields, "eventDate"),
                text(fields, "status"),
                text(fields, "contactEmail"),
                text(fields, "contactWhatsapp"));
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

    /**
     * True when this user posted the report, so the list may offer Delete. A missing owner or
     * a missing user never matches. The Firestore rules check the owner again on every write.
     */
    public boolean isOwnedBy(@Nullable String uid) {
        return uid != null && !uid.isEmpty() && uid.equals(ownerId);
    }

    /** True when the owner got the item back. Any other status counts as open. */
    public boolean isReturned() {
        return "returned".equals(status);
    }

    /** True when this user may still edit the report or mark it returned: their own report, still open. */
    public boolean canBeChangedBy(@Nullable String uid) {
        return isOwnedBy(uid) && !isReturned();
    }

    /** The category for the edit form, or "" when it is not a shared key, so the owner must choose one. */
    @NonNull
    String editableCategory() {
        return Categories.isKnown(category) ? category : "";
    }

    /** The date for the edit form, or "" when it is not a real date (the date picker cannot open on it). */
    @NonNull
    String editableDate() {
        return LostDates.parse(eventDate) == null ? "" : eventDate;
    }

    /** The details line of a card: "Bags · Library · 5 Dec 2026" in the given language. Empty parts are left out. */
    @NonNull
    public String details(@NonNull Locale locale) {
        return ReportLabels.join(CategoryUi.label(category, locale), CampusPlaces.label(location, locale),
                ReportLabels.date(eventDate, locale));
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
                && Objects.equals(ownerId, that.ownerId)
                && Objects.equals(type, that.type)
                && Objects.equals(title, that.title)
                && Objects.equals(description, that.description)
                && Objects.equals(category, that.category)
                && Objects.equals(location, that.location)
                && Objects.equals(eventDate, that.eventDate)
                && Objects.equals(status, that.status)
                && Objects.equals(contactEmail, that.contactEmail)
                && Objects.equals(contactWhatsapp, that.contactWhatsapp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ownerId, type, title, description, category, location, eventDate, status,
                contactEmail, contactWhatsapp);
    }
}
