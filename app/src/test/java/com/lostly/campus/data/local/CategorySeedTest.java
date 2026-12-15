package com.lostly.campus.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.data.Categories;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class CategorySeedTest {
    @Test public void oneRowPerSharedKeyInTheSameOrder() {
        List<CategoryEntity> rows = CategorySeed.rows();
        assertEquals(Categories.KEYS.size(), rows.size());
        for (int i = 0; i < rows.size(); i++) {
            assertEquals(Categories.KEYS.get(i), rows.get(i).key);
            assertEquals(i, rows.get(i).sortOrder);
        }
    }

    @Test public void everyRowHasThreeNamesAndNoIconYet() {
        for (CategoryEntity row : CategorySeed.rows()) {
            assertFalse(row.key, row.nameEn.isEmpty());
            assertFalse(row.key, row.nameTr.isEmpty());
            assertFalse(row.key, row.nameAr.isEmpty());
            assertNull(row.icon);
        }
    }

    @Test public void namesAreRealTranslations() {
        CategoryEntity wallet = CategorySeed.rows().get(Categories.KEYS.indexOf("wallet"));
        assertEquals("Wallet", wallet.nameEn);
        assertEquals("Cüzdan", wallet.nameTr);
        assertEquals("محفظة", wallet.nameAr);
    }

    @Test public void englishNamesAreUnique() {
        Set<String> names = new HashSet<>();
        for (CategoryEntity row : CategorySeed.rows()) assertTrue(row.nameEn, names.add(row.nameEn));
    }

    @Test public void insertArgumentsMatchTheSqlColumns() {
        CategoryEntity keys = CategorySeed.rows().get(1);
        Object[] args = CategorySeed.args(keys);
        assertEquals(6, args.length);
        assertEquals(6, CategorySeed.INSERT_SQL.chars().filter(c -> c == '?').count());
        assertEquals("keys", args[0]);
        assertEquals("Anahtarlar", args[2]);
        assertNull(args[4]);
        assertEquals(1, args[5]);
        assertTrue(CategorySeed.INSERT_SQL.startsWith("INSERT OR IGNORE INTO categories"));
    }

    @Test public void unknownCategoriesFallBackToOther() {
        assertEquals("bags", CategorySeed.safeKey("bags"));
        assertEquals("other", CategorySeed.safeKey("Bags"));
        assertEquals("other", CategorySeed.safeKey("phones"));
        assertEquals("other", CategorySeed.safeKey(null));
    }
}
