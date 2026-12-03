package com.lostly.campus.data;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

/** Shared write contract. IDs and ownership are assigned by the repository, not forms. */
public final class ItemDraft {
    public final String type, title, description, category, location, eventDate;
    public ItemDraft(String type, String title, String description, String category, String location, String eventDate) {
        this.type = type;
        this.title = clean(title);
        this.description = clean(description);
        this.category = clean(category);
        this.location = clean(location);
        this.eventDate = clean(eventDate);
    }
    private static String clean(String value) { return value == null ? "" : value.trim(); }
    public void validate() {
        if (!"lost".equals(type) && !"found".equals(type)) throw new IllegalArgumentException("Choose lost or found.");
        check(title, 1, 100, "Title");
        check(description, 1, 2000, "Description");
        check(category, 1, 50, "Category");
        check(location, 1, 120, "Location");
        if (!eventDate.matches("\\d{4}-\\d{2}-\\d{2}")) throw new IllegalArgumentException("Use YYYY-MM-DD.");
        try { LocalDate.parse(eventDate); }
        catch (DateTimeParseException error) { throw new IllegalArgumentException("Choose a valid date."); }
    }
    private static void check(String value, int min, int max, String label) {
        if (value.length() < min || value.length() > max) throw new IllegalArgumentException(label + " has an invalid length.");
    }
    public Map<String, Object> fields() {
        validate();
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", type);
        fields.put("title", title);
        fields.put("description", description);
        fields.put("category", category);
        fields.put("location", location);
        fields.put("eventDate", eventDate);
        return fields;
    }
}
