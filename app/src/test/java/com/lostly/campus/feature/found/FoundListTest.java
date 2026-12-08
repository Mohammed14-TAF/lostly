package com.lostly.campus.feature.found;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.junit.Test;

public class FoundListTest {
    private static FoundList.Report report(String id, String type, String status) {
        return new FoundList.Report(id, type, "Black umbrella", "accessories", "Library", "2026-12-05", status);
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
        FoundList.Report noLocation = new FoundList.Report("a", "found", "Keys", "keys", null, "2026-12-05", "open");
        assertEquals("Keys · 5 Dec 2026", FoundList.details(noLocation, Locale.ENGLISH));

        FoundList.Report nothing = new FoundList.Report("b", "found", "Keys", null, null, null, "open");
        assertEquals("", FoundList.details(nothing, Locale.ENGLISH));
    }

    @Test
    public void isReturned_onlyForReturnedStatus() {
        assertTrue(FoundList.isReturned(report("a", "found", "returned")));
        assertFalse(FoundList.isReturned(report("b", "found", "open")));
        assertFalse(FoundList.isReturned(report("c", "found", null)));
    }
}
