package com.lostly.campus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Locale;
import org.junit.Test;

public class CampusPlacesTest {
    private static final Locale TURKISH = new Locale("tr");
    private static final Locale ARABIC = new Locale("ar", "EG");

    @Test public void keysAreUniqueAndOtherIsNotOne() {
        assertEquals(CampusPlaces.KEYS.size(), new HashSet<>(CampusPlaces.KEYS).size());
        assertFalse(CampusPlaces.isKnown(CampusPlaces.OTHER));
    }

    @Test public void knownKeysAreNamedInTheAppLanguage() {
        assertEquals("Library", CampusPlaces.label("library", Locale.ENGLISH));
        assertEquals("Kütüphane", CampusPlaces.label("library", TURKISH));
        assertEquals("المكتبة", CampusPlaces.label("library", ARABIC));
        assertEquals("Library", CampusPlaces.label("library", Locale.FRENCH));
    }

    @Test public void everyKeyHasItsOwnNameInAllThreeLanguages() {
        for (Locale locale : new Locale[] {Locale.ENGLISH, TURKISH, ARABIC}) {
            assertEquals(CampusPlaces.KEYS.size(), new HashSet<>(CampusPlaces.labels(locale)).size());
            for (String key : CampusPlaces.KEYS) assertFalse(key, key.equals(CampusPlaces.label(key, locale)));
        }
    }

    @Test public void facultiesAreNamedInAllThreeLanguages() {
        assertNames("tip_fakultesi", "Faculty of Medicine", "Tıp Fakültesi", "كلية الطب");
        assertNames("eczacilik_fakultesi", "Faculty of Pharmacy", "Eczacılık Fakültesi", "كلية الصيدلة");
        assertNames("hukuk_fakultesi", "Faculty of Law", "Hukuk Fakültesi", "كلية الحقوق");
        assertNames("mimarlik_tasarim_fakultesi",
                "Faculty of Architecture and Design", "Mimarlık ve Tasarım Fakültesi", "كلية العمارة والتصميم");
        assertNames("edebiyat_fakultesi", "Faculty of Letters", "Edebiyat Fakültesi", "كلية الآداب");
        assertNames("iletisim_fakultesi", "Faculty of Communication", "İletişim Fakültesi", "كلية الاتصال");
        assertNames("egitim_fakultesi",
                "Kazım Karabekir Faculty of Education", "Kazım Karabekir Eğitim Fakültesi", "كلية التربية");
        assertNames("dis_hekimligi_fakultesi", "Faculty of Dentistry", "Diş Hekimliği Fakültesi", "كلية طب الأسنان");
        assertNames("ilahiyat_fakultesi", "Faculty of Theology", "İlahiyat Fakültesi", "كلية الإلهيات");
        assertNames("iibf",
                "Faculty of Economics and Administrative Sciences", "İktisadi ve İdari Bilimler Fakültesi", "كلية الاقتصاد والعلوم الإدارية");
    }

    private static void assertNames(String key, String english, String turkish, String arabic) {
        assertEquals(english, CampusPlaces.label(key, Locale.ENGLISH));
        assertEquals(turkish, CampusPlaces.label(key, TURKISH));
        assertEquals(arabic, CampusPlaces.label(key, ARABIC));
    }

    @Test public void placesUsedByOldReportsAreStillKnown() {
        for (String key : new String[] {"library", "engineering_faculty", "cafeteria", "main_gate", "dormitories",
                "sports_hall", "block_a", "block_b", "block_c", "mosque", "parking"}) {
            assertTrue(key, CampusPlaces.isKnown(key));
        }
    }

    @Test public void typedPlacesAreShownAsTheyWereWritten() {
        assertEquals("Block c", CampusPlaces.label("Block c", Locale.ENGLISH));
        assertEquals("Library", CampusPlaces.label("Library", TURKISH));
        assertEquals("", CampusPlaces.label(null, Locale.ENGLISH));
    }

    @Test public void searchNamesCoverEveryLanguage() {
        assertEquals("Library Kütüphane المكتبة", CampusPlaces.allNames("library"));
        assertEquals("", CampusPlaces.allNames("Block c"));
        assertEquals("", CampusPlaces.allNames(null));
    }

    @Test public void storedLocationMapsToTheDropdownAndBack() {
        assertEquals("library", CampusPlaces.choiceFor("library"));
        assertEquals(CampusPlaces.OTHER, CampusPlaces.choiceFor("Block c"));
        assertEquals("", CampusPlaces.choiceFor("  "));
        assertEquals("", CampusPlaces.choiceFor(null));
        assertEquals("library", CampusPlaces.value("library", "ignored"));
        assertEquals("Room 5", CampusPlaces.value(CampusPlaces.OTHER, "Room 5"));
        assertEquals("", CampusPlaces.value("", "ignored"));
    }
}
