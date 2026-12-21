package com.lostly.campus.data;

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

    /** English, Turkish and Arabic names per key, in dropdown order. */
    private static final Map<String, String[]> NAMES = new LinkedHashMap<>();
    static {
        NAMES.put("library", new String[] {"Library", "Kütüphane", "المكتبة"});
        NAMES.put("engineering_faculty", new String[] {"Engineering faculty", "Mühendislik Fakültesi", "كلية الهندسة"});
        NAMES.put("cafeteria", new String[] {"Cafeteria", "Kafeterya", "الكافتيريا"});
        NAMES.put("main_gate", new String[] {"Main gate", "Ana kapı", "البوابة الرئيسية"});
        NAMES.put("dormitories", new String[] {"Dormitories", "Yurtlar", "السكن الجامعي"});
        NAMES.put("sports_hall", new String[] {"Sports hall", "Spor salonu", "الصالة الرياضية"});
        NAMES.put("block_a", new String[] {"Block A", "A Blok", "المبنى A"});
        NAMES.put("block_b", new String[] {"Block B", "B Blok", "المبنى B"});
        NAMES.put("block_c", new String[] {"Block C", "C Blok", "المبنى C"});
        NAMES.put("mosque", new String[] {"Mosque", "Cami", "المسجد"});
        NAMES.put("parking", new String[] {"Parking", "Otopark", "موقف السيارات"});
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

    /** The names of all KEYS in that order, for a picker: position i is key i. */
    public static List<String> labels(Locale locale) {
        List<String> labels = new ArrayList<>();
        for (String key : KEYS) labels.add(label(key, locale));
        return labels;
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
