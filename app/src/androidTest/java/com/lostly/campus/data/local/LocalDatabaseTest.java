package com.lostly.campus.data.local;

import static com.lostly.campus.data.local.LiveDataTestUtil.getOrAwaitValue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.database.sqlite.SQLiteConstraintException;
import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.lostly.campus.data.Categories;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Member 1's tables and queries on a real SQLite database (in memory, thrown away after each test).
 * Run on an emulator or phone: right-click the androidTest folder in Android Studio, Run 'Tests in ...'.
 * Copy this file's setup for other DAO tests.
 */
@RunWith(AndroidJUnit4.class)
public class LocalDatabaseTest {
    /** Makes Room's LiveData deliver values straight away, on the test thread. */
    @Rule public InstantTaskExecutorRule instant = new InstantTaskExecutorRule();

    private LostlyDatabase db;

    @Before public void open() {
        db = LostlyDatabase.inMemory(ApplicationProvider.getApplicationContext());
    }

    @After public void close() {
        db.close();
    }

    private static ReportEntity report(String id, String owner, String type, String title, String category,
                                       String date, String status, long created) {
        return new ReportEntity(id, owner, type, title, "", category, "Campus", date, status, created);
    }

    @Test public void everySharedCategoryIsSeeded() {
        assertEquals(Categories.KEYS.size(), db.categories().count());
        assertEquals("محفظة", db.categories().getAll().get(Categories.KEYS.indexOf("wallet")).nameAr);
    }

    @Test(expected = SQLiteConstraintException.class)
    public void aReportNeedsAKnownCategory() {
        db.reports().upsertAll(Collections.singletonList(
                report("x", "bob", "found", "Phone", "phones", "2026-12-12", "open", 1)));
    }

    @Test public void upsertUpdatesInPlaceAndKeepsTheSave() throws Exception {
        db.reports().upsertAll(Collections.singletonList(
                report("F1", "bob", "found", "Wallet", "wallet", "2026-12-12", "open", 1)));
        db.savedReports().save("F1", 100);
        db.reports().upsertAll(Collections.singletonList(
                report("F1", "bob", "found", "Brown wallet", "wallet", "2026-12-12", "open", 1)));

        List<SavedReportRow> saved = getOrAwaitValue(db.savedReports().list());
        assertEquals(1, saved.size());
        assertEquals("Brown wallet", saved.get(0).title);
    }

    @Test public void deletingAReportDeletesItsSave() throws Exception {
        db.reports().upsertAll(Collections.singletonList(
                report("F1", "bob", "found", "Wallet", "wallet", "2026-12-12", "open", 1)));
        db.savedReports().save("F1", 100);
        db.reports().deleteById("F1");
        assertTrue(getOrAwaitValue(db.savedReports().list()).isEmpty());
    }

    @Test public void matchesPairMyLostWithOthersFoundInTheSameWeek() throws Exception {
        db.reports().upsertAll(Arrays.asList(
                report("L1", "me", "lost", "Black wallet", "wallet", "2026-12-10", "open", 3),
                report("L2", "me", "lost", "Phone", "electronics", "2026-12-01", "open", 2),
                report("L3", "me", "lost", "Old keys", "keys", "2026-12-05", "returned", 1),
                report("F1", "bob", "found", "Leather wallet", "wallet", "2026-12-12", "open", 4),
                report("F2", "bob", "found", "Wallet far away", "wallet", "2026-11-20", "open", 5),
                report("F3", "ann", "found", "Samsung phone", "electronics", "2026-12-06", "open", 6),
                report("F4", "ann", "found", "Returned wallet", "wallet", "2026-12-11", "returned", 7),
                report("F5", "me", "found", "My own found wallet", "wallet", "2026-12-10", "open", 8),
                report("F6", "ann", "found", "Keys", "keys", "2026-12-05", "open", 9),
                report("X1", "bob", "lost", "Bob's wallet", "wallet", "2026-12-10", "open", 10)));

        List<ReportMatch> matches = getOrAwaitValue(db.matches().forOwner("me", MatchDao.DEFAULT_DAYS, MatchDao.LIMIT));
        assertEquals(2, matches.size());
        assertEquals("L1", matches.get(0).lostId);
        assertEquals("F1", matches.get(0).foundId);
        assertEquals("L2", matches.get(1).lostId);
        assertEquals("F3", matches.get(1).foundId);
    }

    @Test public void backgroundCheckQueries() {
        assertNull(db.reports().newestCreatedAt());
        assertEquals(0, db.reports().openLostCount("me"));
        db.reports().upsertAll(Arrays.asList(
                report("L1", "me", "lost", "Black wallet", "wallet", "2026-12-10", "open", 3),
                report("L2", "me", "lost", "Old keys", "keys", "2026-12-05", "returned", 1),
                report("X1", "bob", "lost", "Phone", "electronics", "2026-12-10", "open", 2),
                report("F1", "bob", "found", "Leather wallet", "wallet", "2026-12-12", "open", 7)));
        assertEquals(1, db.reports().openLostCount("me"));
        assertEquals(Long.valueOf(7), db.reports().newestCreatedAt());
        List<ReportMatch> matches = db.matches().now("me", MatchDao.DEFAULT_DAYS, MatchDao.LIMIT);
        assertEquals(1, matches.size());
        assertEquals("F1", matches.get(0).foundId);
    }

    @Test public void signOutClearsEverythingButCategories() throws Exception {
        db.reports().upsertAll(Collections.singletonList(
                report("F1", "bob", "found", "Wallet", "wallet", "2026-12-12", "open", 1)));
        db.savedReports().save("F1", 100);
        db.userData().clearAll();

        assertEquals(0, db.reports().count());
        assertTrue(getOrAwaitValue(db.savedReports().list()).isEmpty());
        assertEquals(Categories.KEYS.size(), db.categories().count());
    }
}
