package com.lostly.campus.feature.lost;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class LostListStateTest {
    private static LostReport report(String id, String type) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", type);
        fields.put("title", "Report " + id);
        return LostReport.from(id, fields);
    }

    @Test
    public void lostReports_showTheListInOrder() {
        List<LostReport> newest = Arrays.asList(report("a", "lost"), report("b", "found"), report("c", "lost"));

        LostListState state = LostListState.of(newest, false);

        assertEquals(LostListState.Kind.CONTENT, state.kind);
        assertEquals(2, state.reports.size());
        assertEquals("a", state.reports.get(0).id);
        assertEquals("c", state.reports.get(1).id);
    }

    @Test
    public void returnedReports_stayInTheList() {
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", "lost");
        fields.put("status", "returned");
        LostReport returned = LostReport.from("b", fields);

        LostListState state = LostListState.of(Arrays.asList(report("a", "lost"), returned, report("c", "lost")), false);

        assertEquals(3, state.reports.size());
        assertEquals("b", state.reports.get(1).id);
        assertTrue(state.reports.get(1).isReturned());
        assertEquals(LostListState.Kind.CONTENT, LostListState.of(Collections.singletonList(returned), false).kind);
    }

    @Test
    public void lostReportsFromThePhoneCopy_areShownToo() {
        LostListState state = LostListState.of(Collections.singletonList(report("a", "lost")), true);

        assertEquals(LostListState.Kind.CONTENT, state.kind);
        assertEquals(1, state.reports.size());
    }

    @Test
    public void noLostReports_fromServer_isEmpty() {
        assertEquals(LostListState.Kind.EMPTY, LostListState.of(Collections.emptyList(), false).kind);
        assertEquals(LostListState.Kind.EMPTY,
                LostListState.of(Collections.singletonList(report("a", "found")), false).kind);
    }

    @Test
    public void noLostReports_fromThePhoneCopy_keepsWaitingForTheServer() {
        // Offline, or the first load before the server answers: do not claim there are no reports.
        assertEquals(LostListState.Kind.WAITING, LostListState.of(Collections.emptyList(), true).kind);
        assertEquals(LostListState.Kind.WAITING,
                LostListState.of(Collections.singletonList(report("a", "found")), true).kind);
    }

    @Test
    public void loadingAndError_haveNoReports() {
        assertEquals(LostListState.Kind.LOADING, LostListState.loading().kind);
        assertTrue(LostListState.loading().reports.isEmpty());
        assertEquals(LostListState.Kind.ERROR, LostListState.error().kind);
        assertTrue(LostListState.error().reports.isEmpty());
        assertTrue(LostListState.of(Collections.emptyList(), false).reports.isEmpty());
    }
}
