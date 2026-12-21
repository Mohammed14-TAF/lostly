package com.lostly.campus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.text.Collator;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
            Set<String> labels = new HashSet<>();
            for (String key : CampusPlaces.KEYS) {
                assertFalse(key, key.equals(CampusPlaces.label(key, locale)));
                // The picker reads typed text ignoring case and accents, so names must differ after that too.
                labels.add(SearchText.normalize(CampusPlaces.label(key, locale)));
            }
            assertEquals(CampusPlaces.KEYS.size(), labels.size());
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
                "Faculty of Economics and Administrative Sciences",
                "İktisadi ve İdari Bilimler Fakültesi", "كلية الاقتصاد والعلوم الإدارية");
        assertNames("engineering_faculty", "Faculty of Engineering", "Mühendislik Fakültesi", "كلية الهندسة");
        assertNames("acik_uzaktan_ogretim_fakultesi", "Faculty of Open and Distance Education",
                "Açık ve Uzaktan Öğretim Fakültesi", "كلية التعليم المفتوح والتعليم عن بعد");
        assertNames("fen_fakultesi", "Faculty of Science", "Fen Fakültesi", "كلية العلوم");
        assertNames("guzel_sanatlar_fakultesi", "Faculty of Fine Arts",
                "Güzel Sanatlar Fakültesi", "كلية الفنون الجميلة");
        assertNames("hemsirelik_fakultesi", "Faculty of Nursing", "Hemşirelik Fakültesi", "كلية التمريض");
        assertNames("oltu_beseri_sosyal_bilimler_fakultesi", "Oltu Faculty of Humanities and Social Sciences",
                "Oltu Beşeri ve Sosyal Bilimler Fakültesi", "كلية العلوم الإنسانية والاجتماعية في أولتو");
        assertNames("saglik_bilimleri_fakultesi", "Faculty of Health Sciences",
                "Sağlık Bilimleri Fakültesi", "كلية العلوم الصحية");
        assertNames("spor_bilimleri_fakultesi", "Faculty of Sport Sciences",
                "Spor Bilimleri Fakültesi", "كلية علوم الرياضة");
        assertNames("su_urunleri_fakultesi", "Faculty of Fisheries", "Su Ürünleri Fakültesi", "كلية الثروة السمكية");
        assertNames("turizm_fakultesi", "Faculty of Tourism", "Turizm Fakültesi", "كلية السياحة");
        assertNames("uygulamali_bilimler_fakultesi", "Faculty of Applied Sciences",
                "Uygulamalı Bilimler Fakültesi", "كلية العلوم التطبيقية");
        assertNames("veteriner_fakultesi", "Faculty of Veterinary Medicine",
                "Veteriner Fakültesi", "كلية الطب البيطري");
        assertNames("ziraat_fakultesi", "Faculty of Agriculture", "Ziraat Fakültesi", "كلية الزراعة");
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

    @Test public void institutesAndCentersAreNamedInAllThreeLanguages() {
        assertNames("fen_bilimleri_enstitusu", "Graduate School of Natural Sciences",
                "Fen Bilimleri Enstitüsü", "معهد العلوم الطبيعية");
        assertNames("sosyal_bilimler_enstitusu", "Graduate School of Social Sciences",
                "Sosyal Bilimler Enstitüsü", "معهد العلوم الاجتماعية");
        assertNames("saglik_bilimleri_enstitusu", "Graduate School of Health Sciences",
                "Sağlık Bilimleri Enstitüsü", "معهد العلوم الصحية");
        assertNames("yabanci_diller_yuksekokulu", "School of Foreign Languages",
                "Yabancı Diller Yüksekokulu", "مدرسة اللغات الأجنبية");
        assertNames("saglik_myo", "Vocational School of Health", "Sağlık Meslek Yüksekokulu", "المعهد المهني الصحي");
        assertNames("rektorluk", "Rectorate", "Rektörlük", "رئاسة الجامعة");
        assertNames("bilgisayar_merkezi", "Computer Sciences Center",
                "Bilgisayar Bilimleri Uygulama ve Araştırma Merkezi", "مركز علوم الحاسوب");
        assertNames("daytam", "DAYTAM Research Center", "DAYTAM", "مركز DAYTAM للأبحاث");
        assertNames("nenehatun_kultur_merkezi", "Nenehatun Culture Center",
                "Nenehatun Kültür Merkezi", "مركز نَنه خاتون الثقافي");
    }

    @Test public void pickerListsEveryPlaceOnceSortedInEachLanguage() {
        for (Locale locale : new Locale[] {Locale.ENGLISH, TURKISH, ARABIC}) {
            List<String> keys = CampusPlaces.search("", locale);
            assertEquals(CampusPlaces.KEYS.size(), keys.size());
            assertEquals(new HashSet<>(CampusPlaces.KEYS), new HashSet<>(keys));
            Collator collator = Collator.getInstance(locale);
            for (int i = 1; i < keys.size(); i++) {
                String previous = CampusPlaces.label(keys.get(i - 1), locale);
                String next = CampusPlaces.label(keys.get(i), locale);
                assertTrue(previous + " / " + next, collator.compare(previous, next) < 0);
            }
        }
    }

    @Test public void pickerSearchIgnoresCaseAndAccentsAndCoversEveryLanguage() {
        for (String query : new String[] {"medic", "TIP FAK", "tıp", "الطب"}) {
            assertTrue(query, CampusPlaces.search(query, Locale.ENGLISH).contains("tip_fakultesi"));
        }
        assertEquals(Collections.singletonList("rektorluk"), CampusPlaces.search("rektor", ARABIC));
        assertTrue(CampusPlaces.search("no such place", Locale.ENGLISH).isEmpty());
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
