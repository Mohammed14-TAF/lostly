package com.lostly.campus.data;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** How typed search text is compared, shared by the Found search and the place picker. Plain Java. */
public final class SearchText {
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");

    private SearchText() { }

    /**
     * Makes search text comparable, so "kutuphane" finds "Kütüphane" and "cafe" finds "Café".
     * Steps, in order: trim; turn I ı İ i into "i" (before lower-casing, since "İ" would become
     * two characters); lower-case with Locale.ROOT; fold ş ğ ç ö ü to s g c o u; drop any other
     * accents (NFD, then remove combining marks). Null becomes "".
     */
    public static String normalize(String text) {
        if (text == null) return "";
        String folded = text.trim()
                .replace('I', 'i').replace('ı', 'i').replace('İ', 'i')
                .toLowerCase(Locale.ROOT)
                .replace('ş', 's').replace('ğ', 'g').replace('ç', 'c').replace('ö', 'o').replace('ü', 'u');
        return COMBINING_MARKS.matcher(Normalizer.normalize(folded, Normalizer.Form.NFD)).replaceAll("");
    }
}
