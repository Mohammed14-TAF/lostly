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
}
