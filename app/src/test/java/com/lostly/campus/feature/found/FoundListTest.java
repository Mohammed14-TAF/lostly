package com.lostly.campus.feature.found;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.data.CampusPlaces;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.junit.Test;

public class FoundListTest {
    private static FoundList.Report report(String id, String type, String status) {
        return new FoundList.Report(id, type, "Black umbrella", "Wooden handle", "accessories", "Library", "2026-12-05", status, null, null, null, null, null, null);
    }

    @Test
    public void onlyFound_keepsFoundReportsInOrder() {
        List<FoundList.Report> all = Arrays.asList(
                report("a", "found", "open"),
                report("b", "lost", "open"),
                report("c", "found", "returned"),
                report("d", "lost", "returned"));

        List<FoundList.Report> found = FoundList.onlyFound(all);

        assertEquals(2, found.size());
        assertEquals("a", found.get(0).id);
        assertEquals("c", found.get(1).id);
    }

    @Test
    public void onlyFound_skipsMissingOrUnknownTypes() {
        List<FoundList.Report> all = Arrays.asList(
                report("a", null, "open"),
                report("b", "Found", "open"),
                null,
                report("c", "found", "open"));

        List<FoundList.Report> found = FoundList.onlyFound(all);

        assertEquals(1, found.size());
        assertEquals("c", found.get(0).id);
    }

    @Test
    public void onlyFound_emptyWhenNothingIsFound() {
        assertTrue(FoundList.onlyFound(Arrays.asList(report("a", "lost", "open"))).isEmpty());
        assertTrue(FoundList.onlyFound(Arrays.asList()).isEmpty());
        assertTrue(FoundList.onlyFound(null).isEmpty());
    }

    @Test
    public void details_joinsCategoryLocationAndDate() {
        assertEquals("Accessories · Library · 5 Dec 2026",
                FoundList.details(report("a", "found", "open"), Locale.ENGLISH));
    }

    @Test
    public void details_leavesOutMissingParts() {
        FoundList.Report noLocation = new FoundList.Report("a", "found", "Keys", "Three keys", "keys", null, "2026-12-05", "open", null, null, null, null, null, null);
        assertEquals("Keys · 5 Dec 2026", FoundList.details(noLocation, Locale.ENGLISH));

        FoundList.Report nothing = new FoundList.Report("b", "found", "Keys", null, null, null, null, "open", null, null, null, null, null, null);
        assertEquals("", FoundList.details(nothing, Locale.ENGLISH));
    }

    @Test
    public void isReturned_onlyForReturnedStatus() {
        assertTrue(FoundList.isReturned(report("a", "found", "returned")));
        assertFalse(FoundList.isReturned(report("b", "found", "open")));
        assertFalse(FoundList.isReturned(report("c", "found", null)));
    }

    // ---- filter ----

    private static final List<FoundList.Report> SAMPLE = Arrays.asList(
            new FoundList.Report("phone", "found", "Black Phone", "Cracked screen", "electronics", "Library", "2026-12-01", "open", null, null, null, null, null, null),
            new FoundList.Report("keys", "found", "Car keys", "Toyota key ring", "keys", "Main gate", "2026-12-02", "returned", null, null, null, null, null, null),
            new FoundList.Report("bag", "found", "حقيبة زرقاء", "فيها كتب", "bags", "المكتبة", "2026-12-03", "open", null, null, null, null, null, null),
            new FoundList.Report("card", "found", "Student card", null, "cards", null, "2026-12-04", null, null, null, null, null, null, null));

    private static List<String> ids(List<FoundList.Report> reports) {
        List<String> ids = new ArrayList<>();
        for (FoundList.Report report : reports) ids.add(report.id);
        return ids;
    }

    private static List<String> search(String query) {
        return ids(FoundList.filter(SAMPLE, query, "", false));
    }

    @Test
    public void filter_emptyOrNullQueryKeepsEverythingInOrder() {
        List<String> all = Arrays.asList("phone", "keys", "bag", "card");
        assertEquals(all, search(""));
        assertEquals(all, search(null));
        assertEquals(all, ids(FoundList.filter(SAMPLE, null, null, false)));
    }

    @Test
    public void filter_spacesOnlyMeansNoTextFilter() {
        assertEquals(4, search("   ").size());
        assertEquals(4, search("	 ").size());
    }

    @Test
    public void filter_trimsTheQuery() {
        assertEquals(Arrays.asList("phone"), search("  phone  "));
    }

    @Test
    public void filter_ignoresCase() {
        assertEquals(Arrays.asList("phone"), search("bLACK pHONE"));
        assertEquals(Arrays.asList("phone"), search("LIBRARY"));
    }

    @Test
    public void filter_matchesTitleDescriptionOrLocation() {
        assertEquals(Arrays.asList("keys"), search("car keys"));
        assertEquals(Arrays.asList("keys"), search("toyota"));
        assertEquals(Arrays.asList("keys"), search("main gate"));
    }

    @Test
    public void filter_doesNotMatchDate() {
        assertTrue(search("2026-12-01").isEmpty());
    }

    @Test
    public void filter_matchesCategoryKey() {
        assertEquals(Arrays.asList("phone"), search("electronics"));
        assertEquals(Arrays.asList("phone"), search("Electronics"));
        assertEquals(Arrays.asList("card"), search(" CARDS "));
    }

    @Test
    public void filter_matchesTheShownCategoryNameInEveryLanguage() {
        assertEquals(Arrays.asList("bag"), search("حقائب"));
        assertEquals(Arrays.asList("bag"), search("çantalar"));
        assertEquals(Arrays.asList("phone"), search("Elektronik"));
        assertEquals(Arrays.asList("keys"), search("مفاتيح"));
    }

    @Test
    public void filter_matchesArabicText() {
        assertEquals(Arrays.asList("bag"), search("حقيبة"));
        assertEquals(Arrays.asList("bag"), search(" كتب "));
        assertEquals(Arrays.asList("bag"), search("المكتبة"));
    }

    @Test
    public void filter_missingFieldsDoNotCrash() {
        assertEquals(Arrays.asList("card"), search("student"));
    }

    @Test
    public void filter_byCategory() {
        assertEquals(Arrays.asList("keys"), ids(FoundList.filter(SAMPLE, "", "keys", false)));
        assertTrue(FoundList.filter(SAMPLE, "", "books", false).isEmpty());
    }

    @Test
    public void filter_categoryAndTextTogether() {
        assertEquals(Arrays.asList("phone"), ids(FoundList.filter(SAMPLE, "black", "electronics", false)));
        assertTrue(FoundList.filter(SAMPLE, "black", "keys", false).isEmpty());
    }

    @Test
    public void filter_hideReturned() {
        assertEquals(Arrays.asList("phone", "bag", "card"), ids(FoundList.filter(SAMPLE, "", "", true)));
        assertTrue(FoundList.filter(SAMPLE, "toyota", "", true).isEmpty());
    }

    @Test
    public void filter_noMatches() {
        assertTrue(search("umbrella").isEmpty());
    }

    @Test
    public void filter_nullListOrNullRows() {
        assertTrue(FoundList.filter(null, "x", "", false).isEmpty());
        assertEquals(Arrays.asList("phone"),
                ids(FoundList.filter(Arrays.asList(null, SAMPLE.get(0)), "", "", false)));
    }

    // ---- filter: English and Turkish letters, accents ----

    private static List<String> searchIn(String query, FoundList.Report... reports) {
        return ids(FoundList.filter(Arrays.asList(reports), query, "", false));
    }

    private static FoundList.Report titled(String id, String title) {
        return new FoundList.Report(id, "found", title, null, "other", null, "2026-12-01", "open", null, null, null, null, null, null);
    }

    @Test
    public void filter_foldsTurkishLetters() {
        assertEquals(Arrays.asList("a"), searchIn("kutuphane", titled("a", "Kütüphane")));
        assertEquals(Arrays.asList("a"), searchIn("canta", titled("a", "Çanta")));
        assertEquals(Arrays.asList("a"), searchIn("SARJ", titled("a", "şarj aleti")));
        assertEquals(Arrays.asList("a"), searchIn("dogru", titled("a", "DOĞRU")));
        assertEquals(Arrays.asList("a"), searchIn("ogrenci", titled("a", "Öğrenci kartı")));
    }

    @Test
    public void filter_treatsAllFormsOfIAsTheSame() {
        FoundList.Report dotted = titled("dotted", "İSTANBUL");
        FoundList.Report plain = titled("plain", "ISTANBUL");
        assertEquals(Arrays.asList("dotted", "plain"), searchIn("istanbul", dotted, plain));
        assertEquals(Arrays.asList("dotted", "plain"), searchIn("ıstanbul", dotted, plain));
        assertEquals(Arrays.asList("a"), searchIn("isik", titled("a", "Işık")));
        assertEquals(Arrays.asList("a"), searchIn("IŞIK", titled("a", "ışık")));
    }

    @Test
    public void filter_turkishQueryFindsPlainText() {
        assertEquals(Arrays.asList("a"), searchIn("Kütüphane", titled("a", "kutuphane")));
    }

    @Test
    public void filter_removesOtherAccents() {
        assertEquals(Arrays.asList("a"), searchIn("cafe", titled("a", "Café")));
        assertEquals(Arrays.asList("a"), searchIn("CAFÉ", titled("a", "cafe")));
        assertEquals(Arrays.asList("a"), searchIn("naive", titled("a", "naïve")));
    }

    @Test
    public void filter_foldingDoesNotMatchDifferentWords() {
        assertTrue(searchIn("kitap", titled("a", "Kütüphane")).isEmpty());
    }

    @Test
    public void filter_findsACampusPlaceByItsNameInAnyLanguage() {
        for (String query : new String[] {"library", "Kütüphane", "kutuphane", "المكتبة"}) {
            assertEquals(query, 1, FoundList.filter(Arrays.asList(at("library")), query, "", false).size());
        }
        assertEquals(1, FoundList.filter(Arrays.asList(at("Block c")), "block", "", false).size());
        assertTrue(FoundList.filter(Arrays.asList(at("library")), "gate", "", false).isEmpty());
    }

    @Test
    public void filter_findsAFacultyByItsNameInAnyLanguage() {
        assertEquals(1, FoundList.filter(Arrays.asList(at("tip_fakultesi")), "tip fakultesi", "", false).size());
        assertEquals(1, FoundList.filter(Arrays.asList(at("iletisim_fakultesi")), "iletisim", "", false).size());
        for (String key : CampusPlaces.KEYS) {
            for (Locale locale : new Locale[] {Locale.ENGLISH, new Locale("tr"), new Locale("ar")}) {
                String shown = CampusPlaces.label(key, locale);
                assertEquals(shown, 1, FoundList.filter(Arrays.asList(at(key)), shown, "", false).size());
            }
        }
    }

    private static FoundList.Report at(String location) {
        return new FoundList.Report("a", "found", "Umbrella", "Black", "other", location, "2026-12-05", "open", null, null, null, null, null, null);
    }
}
