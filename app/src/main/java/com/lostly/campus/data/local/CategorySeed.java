package com.lostly.campus.data.local;

import androidx.annotation.NonNull;
import com.lostly.campus.data.Categories;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The rows of the local "categories" table, built from Categories.KEYS so the two lists never drift apart.
 * LostlyDatabase inserts them with INSERT OR IGNORE every time it opens, so a key added later appears too.
 */
public final class CategorySeed {
    /** Names per key: English, Turkish, Arabic. */
    private static final Map<String, String[]> NAMES = new HashMap<>();
    static {
        NAMES.put("electronics", new String[] {"Electronics", "Elektronik", "إلكترونيات"});
        NAMES.put("keys", new String[] {"Keys", "Anahtarlar", "مفاتيح"});
        NAMES.put("cards", new String[] {"Cards", "Kartlar", "بطاقات"});
        NAMES.put("wallet", new String[] {"Wallet", "Cüzdan", "محفظة"});
        NAMES.put("bags", new String[] {"Bags", "Çantalar", "حقائب"});
        NAMES.put("books", new String[] {"Books", "Kitaplar", "كتب"});
        NAMES.put("clothing", new String[] {"Clothing", "Giyim", "ملابس"});
        NAMES.put("accessories", new String[] {"Accessories", "Aksesuarlar", "إكسسوارات"});
        NAMES.put("other", new String[] {"Other", "Diğer", "أخرى"});
    }

    /** The SQL LostlyDatabase runs once per row, with {@link #args(CategoryEntity)}. */
    public static final String INSERT_SQL = "INSERT OR IGNORE INTO categories "
            + "(`key`, name_en, name_tr, name_ar, icon, sort_order) VALUES (?, ?, ?, ?, ?, ?)";

    private CategorySeed() { }

    /** One row per key in Categories.KEYS, in the same order. A key without names falls back to its English capitalised form. */
    @NonNull
    public static List<CategoryEntity> rows() {
        List<CategoryEntity> rows = new ArrayList<>();
        for (int i = 0; i < Categories.KEYS.size(); i++) {
            String key = Categories.KEYS.get(i);
            String[] names = NAMES.get(key);
            if (names == null) {
                String fallback = Character.toUpperCase(key.charAt(0)) + key.substring(1);
                names = new String[] {fallback, fallback, fallback};
            }
            rows.add(new CategoryEntity(key, names[0], names[1], names[2], null, i));
        }
        return Collections.unmodifiableList(rows);
    }

    /** The bind arguments for {@link #INSERT_SQL}. */
    @NonNull
    public static Object[] args(@NonNull CategoryEntity row) {
        return new Object[] {row.key, row.nameEn, row.nameTr, row.nameAr, row.icon, row.sortOrder};
    }

    /** Maps a category from Firestore to a key the foreign key accepts: unknown or missing keys become "other". */
    @NonNull
    public static String safeKey(String key) {
        return Categories.isKnown(key) ? key : "other";
    }
}
