package com.lostly.campus.data;

import org.junit.Test;
import static org.junit.Assert.*;

public class ItemDraftTest {
    private ItemDraft draft(String type, String title, String date) {
        return new ItemDraft(type, title, "Black notebook", "Books", "Library", date);
    }
    @Test public void trimsInputAndLeavesOwnershipToRepository() {
        ItemDraft item = draft("lost", "  Notebook  ", "2026-12-03");
        assertEquals("Notebook", item.fields().get("title"));
        assertFalse(item.fields().containsKey("ownerId"));
        assertFalse(item.fields().containsKey("createdAt"));
    }
    @Test public void acceptsLeapDay() { draft("found", "Notebook", "2024-02-29").validate(); }
    @Test(expected = IllegalArgumentException.class) public void rejectsImpossibleDate() { draft("lost", "Notebook", "2025-02-29").validate(); }
    @Test(expected = IllegalArgumentException.class) public void rejectsBlankTitle() { draft("lost", "   ", "2026-12-03").validate(); }
    @Test(expected = IllegalArgumentException.class) public void rejectsUnknownType() { draft("other", "Notebook", "2026-12-03").validate(); }
    @Test(expected = IllegalArgumentException.class) public void rejectsLongTitle() { draft("lost", new String(new char[101]).replace('\0', 'a'), "2026-12-03").validate(); }
}
