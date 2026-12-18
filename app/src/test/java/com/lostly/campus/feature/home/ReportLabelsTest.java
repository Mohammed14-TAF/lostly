package com.lostly.campus.feature.home;

import static org.junit.Assert.assertEquals;

import java.util.Locale;
import org.junit.Test;

public class ReportLabelsTest {
    @Test public void categoryKeysAreCapitalised() {
        assertEquals("Bags", ReportLabels.category("bags"));
        assertEquals("Keys", ReportLabels.category("  keys "));
        assertEquals("", ReportLabels.category(null));
        assertEquals("", ReportLabels.category("  "));
    }

    @Test public void datesAreShortAndReadable() {
        assertEquals("5 Dec 2026", ReportLabels.date("2026-12-05", Locale.ENGLISH));
        assertEquals("not-a-date", ReportLabels.date("not-a-date", Locale.ENGLISH));
        assertEquals("", ReportLabels.date(null, Locale.ENGLISH));
    }

    @Test public void joinSkipsEmptyParts() {
        assertEquals("Lost · Bags · Library", ReportLabels.join("Lost", "Bags", "", null, "Library"));
        assertEquals("", ReportLabels.join());
    }

    @Test public void joinIsolatesPartsWhenDirectionsMix() {
        String fsi = ReportLabels.FSI;
        String pdi = ReportLabels.PDI;
        // An English place in Arabic text: the day stays with its month, not with "Library".
        assertEquals(fsi + "حقائب" + pdi + " · " + fsi + "Library" + pdi + " · " + fsi + "5 ديسمبر 2026" + pdi,
                ReportLabels.join("حقائب", "Library", "5 ديسمبر 2026"));
        // An Arabic place in English text.
        assertEquals(fsi + "Bags" + pdi + " · " + fsi + "المكتبة" + pdi + " · " + fsi + "5 Dec 2026" + pdi,
                ReportLabels.join("Bags", " المكتبة ", "", "5 Dec 2026"));
    }

    @Test public void joinLeavesOneDirectionTextAlone() {
        assertEquals("حقائب · المكتبة · 22", ReportLabels.join("حقائب", "المكتبة", "22"));
        assertEquals("Çantalar · Kütüphane · 4 Ara 2026", ReportLabels.join("Çantalar", "Kütüphane", "4 Ara 2026"));
    }
}
