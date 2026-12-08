package com.lostly.campus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import org.junit.Test;

public class CategoriesTest {
    @Test public void listIsTheOneTheTeamAgreed() {
        assertEquals(Arrays.asList("electronics", "keys", "cards", "wallet", "bags", "books", "clothing", "accessories", "other"),
                Categories.KEYS);
    }

    @Test public void onlyListedKeysAreKnown() {
        assertTrue(Categories.isKnown("wallet"));
        assertFalse(Categories.isKnown("Wallet"));
        assertFalse(Categories.isKnown("phones"));
        assertFalse(Categories.isKnown(null));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void listCannotBeChangedAtRuntime() {
        Categories.KEYS.add("pets");
    }
}
