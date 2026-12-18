package com.lostly.campus.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.lostly.campus.R;
import com.lostly.campus.data.Categories;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.Test;

public class CategoryUiTest {
    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final Locale ARABIC = Locale.forLanguageTag("ar");

    @Test
    public void icon_everyKeyHasItsOwnIcon() {
        Set<Integer> icons = new HashSet<>();
        for (String key : Categories.KEYS) icons.add(CategoryUi.icon(key));
        assertEquals(Categories.KEYS.size(), icons.size());
    }

    @Test
    public void icon_onlyOtherUsesTheOtherIcon() {
        for (String key : Categories.KEYS) {
            if (!"other".equals(key)) assertNotEquals(key, R.drawable.ic_category_other, CategoryUi.icon(key));
        }
    }

    @Test
    public void icon_unknownOrMissingKeyGetsOther() {
        assertEquals(R.drawable.ic_category_other, CategoryUi.icon("phone"));
        assertEquals(R.drawable.ic_category_other, CategoryUi.icon(""));
        assertEquals(R.drawable.ic_category_other, CategoryUi.icon(null));
    }

    @Test
    public void label_inEachLanguage() {
        assertEquals("Bags", CategoryUi.label("bags", Locale.ENGLISH));
        assertEquals("Çantalar", CategoryUi.label("bags", TURKISH));
        assertEquals("حقائب", CategoryUi.label("bags", ARABIC));
    }

    @Test
    public void label_otherLanguagesGetEnglish() {
        assertEquals("Wallet", CategoryUi.label("wallet", Locale.GERMAN));
    }

    @Test
    public void label_everyKeyHasANameInEveryLanguage() {
        for (String key : Categories.KEYS) {
            for (Locale locale : new Locale[] {Locale.ENGLISH, TURKISH, ARABIC}) {
                assertNotEquals(key + " " + locale, "", CategoryUi.label(key, locale));
            }
        }
    }

    @Test
    public void label_unknownKeyFallsBackToCapitalised() {
        assertEquals("Phone", CategoryUi.label("phone", ARABIC));
    }

    @Test
    public void label_emptyOrMissingIsEmpty() {
        assertEquals("", CategoryUi.label(null, Locale.ENGLISH));
        assertEquals("", CategoryUi.label("  ", Locale.ENGLISH));
    }

    @Test
    public void labels_followCategoryKeysOrder() {
        List<String> labels = CategoryUi.labels(TURKISH);
        assertEquals(Categories.KEYS.size(), labels.size());
        assertEquals("Çantalar", labels.get(Categories.KEYS.indexOf("bags")));
    }

    @Test
    public void allNames_joinsTheThreeLanguages() {
        assertEquals("Bags Çantalar حقائب", CategoryUi.allNames("bags"));
        assertEquals("", CategoryUi.allNames("phone"));
        assertEquals("", CategoryUi.allNames(null));
    }

    @Test
    public void label_trimsTheKey() {
        assertEquals("Keys", CategoryUi.label(" keys ", Locale.ENGLISH));
    }
}
