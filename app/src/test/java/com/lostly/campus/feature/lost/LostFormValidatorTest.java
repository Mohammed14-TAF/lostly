package com.lostly.campus.feature.lost;

import com.lostly.campus.data.Categories;
import com.lostly.campus.data.ItemDraft;
import org.junit.Test;
import java.time.LocalDate;
import static org.junit.Assert.*;

public class LostFormValidatorTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);

    private static String repeat(char c, int count) {
        return new String(new char[count]).replace('\0', c);
    }

    private static LostFormValidator.Result check(String title, String description, String category,
                                                  String location, String date) {
        return LostFormValidator.validate(title, description, category, location, date, TODAY);
    }

    @Test public void acceptsCompleteForm() {
        LostFormValidator.Result result = check("Blue water bottle", "Steel, with stickers", "other", "Library, 2nd floor", "2026-12-05");
        assertTrue(result.isValid());
    }

    @Test public void requiresEveryField() {
        LostFormValidator.Result result = check("  ", null, "", "\n", "");
        assertFalse(result.isValid());
        assertEquals(LostFormValidator.Error.REQUIRED, result.title);
        assertEquals(LostFormValidator.Error.REQUIRED, result.description);
        assertEquals(LostFormValidator.Error.REQUIRED, result.category);
        assertEquals(LostFormValidator.Error.REQUIRED, result.location);
        assertEquals(LostFormValidator.Error.REQUIRED, result.eventDate);
    }

    @Test public void enforcesSharedLengthLimits() {
        LostFormValidator.Result tooLong = check(repeat('a', 101), repeat('b', 2001), "keys", repeat('d', 121), "2026-12-05");
        assertEquals(LostFormValidator.Error.TOO_LONG, tooLong.title);
        assertEquals(LostFormValidator.Error.TOO_LONG, tooLong.description);
        assertNull(tooLong.category);
        assertEquals(LostFormValidator.Error.TOO_LONG, tooLong.location);

        LostFormValidator.Result atLimit = check(repeat('a', 100), repeat('b', 2000), "keys", repeat('d', 120), "2026-12-05");
        assertTrue(atLimit.isValid());
    }

    @Test public void acceptsEverySharedCategoryKey() {
        for (String key : Categories.KEYS) {
            assertNull(key, check("a", "b", key, "Gym", "2026-12-05").category);
        }
    }

    @Test public void rejectsCategoriesOutsideTheSharedList() {
        assertEquals(LostFormValidator.Error.REQUIRED, check("a", "b", "Keys", "Gym", "2026-12-05").category);
        assertEquals(LostFormValidator.Error.REQUIRED, check("a", "b", " keys ", "Gym", "2026-12-05").category);
        assertEquals(LostFormValidator.Error.REQUIRED, check("a", "b", "phones", "Gym", "2026-12-05").category);
        assertEquals(LostFormValidator.Error.REQUIRED, check("a", "b", null, "Gym", "2026-12-05").category);
    }

    @Test public void countsLengthAfterTrimming() {
        assertTrue(check("  " + repeat('a', 100) + "  ", "x", "keys", "Gym", "2026-12-05").isValid());
    }

    @Test public void rejectsImpossibleAndFutureDates() {
        assertEquals(LostFormValidator.Error.INVALID_DATE, check("a", "b", "keys", "Gym", "2025-02-29").eventDate);
        assertEquals(LostFormValidator.Error.INVALID_DATE, check("a", "b", "keys", "Gym", "06/12/2026").eventDate);
        assertEquals(LostFormValidator.Error.FUTURE_DATE, check("a", "b", "keys", "Gym", "2026-12-07").eventDate);
        assertNull(check("a", "b", "keys", "Gym", "2026-12-06").eventDate);
    }

    @Test public void validFormAlsoPassesSharedItemDraft() {
        String title = repeat('a', 100), description = repeat('b', 2000), location = repeat('d', 120);
        assertTrue(check(title, description, "electronics", location, "2024-02-29").isValid());
        new ItemDraft("lost", title, description, "electronics", location, "2024-02-29").validate();
    }
}
