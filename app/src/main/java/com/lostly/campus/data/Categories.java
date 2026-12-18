package com.lostly.campus.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The one list of report categories, shared by the Lost form, the Found form and search.
 * The key is what Firestore stores; show it with {@code CategoryUi.label(key, locale)} (ui/CategoryUi), which
 * also gives its icon.
 * Change this list only after the whole team agrees.
 */
public final class Categories {
    public static final List<String> KEYS = Collections.unmodifiableList(Arrays.asList(
            "electronics", "keys", "cards", "wallet", "bags", "books", "clothing", "accessories", "other"));

    private Categories() { }

    public static boolean isKnown(String key) {
        return key != null && KEYS.contains(key);
    }
}
