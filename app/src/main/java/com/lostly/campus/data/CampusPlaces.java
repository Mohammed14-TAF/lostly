package com.lostly.campus.data;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The one list of campus places, offered by the Lost and Found forms. A report's "location" field holds either one of
 * these keys or the text a student typed under "Other place" (older reports are all typed text).
 * Show it with {@link #label}. Plain Java, so it runs in unit tests.
 * Renaming or removing a key leaves existing reports showing the bare key, so only add to this list.
 */
public final class CampusPlaces {
    /** The dropdown choice for a typed place. It is never stored. */
    public static final String OTHER = "other_place";

    /** English, Turkish and Arabic names per key. */
    private static final Map<String, String[]> NAMES = new LinkedHashMap<>();
    static {
        NAMES.put("library", new String[] {"Library", "Kütüphane", "المكتبة"});
        NAMES.put("cafeteria", new String[] {"Cafeteria", "Kafeterya", "الكافتيريا"});
        NAMES.put("main_gate", new String[] {"Main gate", "Ana kapı", "البوابة الرئيسية"});
        NAMES.put("dormitories", new String[] {"Dormitories", "Yurtlar", "السكن الجامعي"});
        NAMES.put("sports_hall", new String[] {"Sports hall", "Spor salonu", "الصالة الرياضية"});
        NAMES.put("block_a", new String[] {"Block A", "A Blok", "المبنى A"});
        NAMES.put("block_b", new String[] {"Block B", "B Blok", "المبنى B"});
        NAMES.put("block_c", new String[] {"Block C", "C Blok", "المبنى C"});
        NAMES.put("mosque", new String[] {"Mosque", "Cami", "المسجد"});
        NAMES.put("parking", new String[] {"Parking", "Otopark", "موقف السيارات"});
        // The 23 faculties on atauni.edu.tr/fakulteler (December 2026), kept together.
        NAMES.put("engineering_faculty",
                new String[] {"Faculty of Engineering", "Mühendislik Fakültesi", "كلية الهندسة"});
        NAMES.put("tip_fakultesi", new String[] {"Faculty of Medicine", "Tıp Fakültesi", "كلية الطب"});
        NAMES.put("eczacilik_fakultesi", new String[] {"Faculty of Pharmacy", "Eczacılık Fakültesi", "كلية الصيدلة"});
        NAMES.put("hukuk_fakultesi", new String[] {"Faculty of Law", "Hukuk Fakültesi", "كلية الحقوق"});
        NAMES.put("mimarlik_tasarim_fakultesi",
                new String[] {"Faculty of Architecture and Design", "Mimarlık ve Tasarım Fakültesi",
                        "كلية العمارة والتصميم"});
        NAMES.put("edebiyat_fakultesi", new String[] {"Faculty of Letters", "Edebiyat Fakültesi", "كلية الآداب"});
        NAMES.put("iletisim_fakultesi",
                new String[] {"Faculty of Communication", "İletişim Fakültesi", "كلية الاتصال"});
        NAMES.put("egitim_fakultesi",
                new String[] {"Kazım Karabekir Faculty of Education", "Kazım Karabekir Eğitim Fakültesi",
                        "كلية التربية"});
        NAMES.put("dis_hekimligi_fakultesi",
                new String[] {"Faculty of Dentistry", "Diş Hekimliği Fakültesi", "كلية طب الأسنان"});
        NAMES.put("ilahiyat_fakultesi", new String[] {"Faculty of Theology", "İlahiyat Fakültesi", "كلية الإلهيات"});
        NAMES.put("iibf",
                new String[] {"Faculty of Economics and Administrative Sciences",
                        "İktisadi ve İdari Bilimler Fakültesi", "كلية الاقتصاد والعلوم الإدارية"});
        NAMES.put("acik_uzaktan_ogretim_fakultesi",
                new String[] {"Faculty of Open and Distance Education",
                        "Açık ve Uzaktan Öğretim Fakültesi", "كلية التعليم المفتوح والتعليم عن بعد"});
        NAMES.put("fen_fakultesi", new String[] {"Faculty of Science", "Fen Fakültesi", "كلية العلوم"});
        NAMES.put("guzel_sanatlar_fakultesi",
                new String[] {"Faculty of Fine Arts", "Güzel Sanatlar Fakültesi", "كلية الفنون الجميلة"});
        NAMES.put("hemsirelik_fakultesi", new String[] {"Faculty of Nursing", "Hemşirelik Fakültesi", "كلية التمريض"});
        NAMES.put("oltu_beseri_sosyal_bilimler_fakultesi",
                new String[] {"Oltu Faculty of Humanities and Social Sciences",
                        "Oltu Beşeri ve Sosyal Bilimler Fakültesi", "كلية العلوم الإنسانية والاجتماعية في أولتو"});
        NAMES.put("saglik_bilimleri_fakultesi",
                new String[] {"Faculty of Health Sciences", "Sağlık Bilimleri Fakültesi", "كلية العلوم الصحية"});
        NAMES.put("spor_bilimleri_fakultesi",
                new String[] {"Faculty of Sport Sciences", "Spor Bilimleri Fakültesi", "كلية علوم الرياضة"});
        NAMES.put("su_urunleri_fakultesi",
                new String[] {"Faculty of Fisheries", "Su Ürünleri Fakültesi", "كلية الثروة السمكية"});
        NAMES.put("turizm_fakultesi", new String[] {"Faculty of Tourism", "Turizm Fakültesi", "كلية السياحة"});
        NAMES.put("uygulamali_bilimler_fakultesi",
                new String[] {"Faculty of Applied Sciences", "Uygulamalı Bilimler Fakültesi", "كلية العلوم التطبيقية"});
        NAMES.put("veteriner_fakultesi",
                new String[] {"Faculty of Veterinary Medicine", "Veteriner Fakültesi", "كلية الطب البيطري"});
        NAMES.put("ziraat_fakultesi", new String[] {"Faculty of Agriculture", "Ziraat Fakültesi", "كلية الزراعة"});
        // Institutes, schools and centers.
        NAMES.put("fen_bilimleri_enstitusu",
                new String[] {"Graduate School of Natural Sciences", "Fen Bilimleri Enstitüsü",
                        "معهد العلوم الطبيعية"});
        NAMES.put("sosyal_bilimler_enstitusu",
                new String[] {"Graduate School of Social Sciences", "Sosyal Bilimler Enstitüsü",
                        "معهد العلوم الاجتماعية"});
        NAMES.put("saglik_bilimleri_enstitusu",
                new String[] {"Graduate School of Health Sciences", "Sağlık Bilimleri Enstitüsü",
                        "معهد العلوم الصحية"});
        NAMES.put("yabanci_diller_yuksekokulu",
                new String[] {"School of Foreign Languages", "Yabancı Diller Yüksekokulu", "مدرسة اللغات الأجنبية"});
        NAMES.put("saglik_myo",
                new String[] {"Vocational School of Health", "Sağlık Meslek Yüksekokulu", "المعهد المهني الصحي"});
        NAMES.put("rektorluk", new String[] {"Rectorate", "Rektörlük", "رئاسة الجامعة"});
        NAMES.put("bilgisayar_merkezi",
                new String[] {"Computer Sciences Center", "Bilgisayar Bilimleri Uygulama ve Araştırma Merkezi",
                        "مركز علوم الحاسوب"});
        NAMES.put("daytam", new String[] {"DAYTAM Research Center", "DAYTAM", "مركز DAYTAM للأبحاث"});
        NAMES.put("nenehatun_kultur_merkezi",
                new String[] {"Nenehatun Culture Center", "Nenehatun Kültür Merkezi", "مركز نَنه خاتون الثقافي"});
    }

    public static final List<String> KEYS = Collections.unmodifiableList(new ArrayList<>(NAMES.keySet()));

    private CampusPlaces() { }

    public static boolean isKnown(String key) {
        return key != null && NAMES.containsKey(key);
    }

    /**
     * A known key becomes its Turkish, Arabic or (any other language) English name; typed text is returned as it is;
     * null becomes "".
     */
    public static String label(String location, Locale locale) {
        if (location == null) return "";
        String[] names = NAMES.get(location.trim());
        if (names == null) return location;
        String language = locale.getLanguage();
        if ("tr".equals(language)) return names[1];
        if ("ar".equals(language)) return names[2];
        return names[0];
    }

    /**
     * For the picker: the keys whose English, Turkish or Arabic name contains {@code query} (all of them when it is
     * blank), sorted by their name in the given language.
     */
    public static List<String> search(String query, Locale locale) {
        String needle = SearchText.normalize(query);
        List<String> keys = new ArrayList<>();
        for (String key : KEYS) {
            if (SearchText.normalize(allNames(key)).contains(needle)) keys.add(key);
        }
        Collator collator = Collator.getInstance(locale);
        keys.sort((a, b) -> collator.compare(label(a, locale), label(b, locale)));
        return keys;
    }

    /** The English, Turkish and Arabic names in one text, for search. Unknown keys give "". */
    public static String allNames(String key) {
        String[] names = key == null ? null : NAMES.get(key.trim());
        return names == null ? "" : String.join(" ", names);
    }

    /** Which dropdown choice shows a stored location: its key, {@link #OTHER} for typed text, "" when empty. */
    public static String choiceFor(String location) {
        String clean = location == null ? "" : location.trim();
        if (clean.isEmpty()) return "";
        return isKnown(clean) ? clean : OTHER;
    }

    /** What to store: the chosen key, or the typed text when the choice is {@link #OTHER}. */
    public static String value(String choice, String typed) {
        return OTHER.equals(choice) ? typed : choice;
    }
}
