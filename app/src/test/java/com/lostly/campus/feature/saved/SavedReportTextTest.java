package com.lostly.campus.feature.saved;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Locale;
import org.junit.Test;

public class SavedReportTextTest {
    private static String name(Locale locale) {
        return SavedReportText.categoryName(locale, "Bags", "Çantalar", "حقائب");
    }

    @Test public void turkishUsesTurkishName() { assertEquals("Çantalar", name(new Locale("tr", "TR"))); }

    @Test public void arabicUsesArabicName() { assertEquals("حقائب", name(new Locale("ar"))); }

    @Test public void englishAndOtherLanguagesUseEnglishName() {
        assertEquals("Bags", name(Locale.ENGLISH));
        assertEquals("Bags", name(Locale.FRENCH));
    }

    @Test public void missingLocaleUsesEnglishName() { assertEquals("Bags", name(null)); }

    @Test public void noteIsTrimmed() { assertEquals("blue bag", SavedReportText.cleanNote("  blue bag \n")); }

    @Test public void nullEmptyAndBlankNotesBecomeNull() {
        assertNull(SavedReportText.cleanNote(null));
        assertNull(SavedReportText.cleanNote(""));
        assertNull(SavedReportText.cleanNote("  \t\n "));
    }

    @Test public void turkishLettersAreKept() { assertEquals("İçerde çanta", SavedReportText.cleanNote(" İçerde çanta ")); }

    @Test public void noteOf200CharactersIsKept() {
        String note = "a".repeat(200);
        assertEquals(note, SavedReportText.cleanNote(note));
    }

    @Test public void longerNoteIsCutTo200() {
        assertEquals(200, SavedReportText.cleanNote("a".repeat(250)).length());
    }

    @Test public void spacesAreTrimmedBeforeCutting() {
        assertEquals(200, SavedReportText.cleanNote("  " + "a".repeat(250)).length());
    }

    @Test public void cutDoesNotLeaveTrailingSpace() {
        assertEquals("a".repeat(199), SavedReportText.cleanNote("a".repeat(199) + " bbb"));
    }

    @Test public void cutDoesNotSplitAnEmoji() {
        String cut = SavedReportText.cleanNote("a".repeat(199) + "😀😀");
        assertEquals("a".repeat(199), cut);
    }
}
