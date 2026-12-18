package com.lostly.campus.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The local Room (SQLite) database on the phone. Firestore stays the shared source of reports;
 * this database keeps a read copy of them plus per-phone tables (saved reports, search history)
 * so the app can use SQL joins and work offline.
 *
 * Changing a table means raising {@code version} and adding a Migration; ask Member 1 first.
 */
@Database(
        entities = {
                CategoryEntity.class,
                ReportEntity.class,
                SavedReportEntity.class,
                SearchHistoryEntity.class
        },
        version = 1,
        exportSchema = false)
public abstract class LostlyDatabase extends RoomDatabase {
    private static final String NAME = "lostly.db";
    private static volatile LostlyDatabase instance;

    /** Runs database writes off the main thread. Share it instead of creating new threads. */
    public static final ExecutorService WRITE_EXECUTOR = Executors.newSingleThreadExecutor();

    public abstract CategoryDao categories();

    public abstract ReportDao reports();

    public abstract MatchDao matches();

    public abstract UserDataDao userData();

    public abstract SavedReportDao savedReports();

    public abstract SearchHistoryDao searchHistory();

    public abstract StatsDao stats();

    /** The one database for the whole app. */
    @NonNull
    public static LostlyDatabase get(@NonNull Context context) {
        LostlyDatabase result = instance;
        if (result == null) {
            synchronized (LostlyDatabase.class) {
                result = instance;
                if (result == null) {
                    result = Room.databaseBuilder(context.getApplicationContext(), LostlyDatabase.class, NAME)
                            .addCallback(SEED_CATEGORIES)
                            .build();
                    instance = result;
                }
            }
        }
        return result;
    }

    /** Builds a throwaway database in memory, for tests. */
    @NonNull
    public static LostlyDatabase inMemory(@NonNull Context context) {
        return Room.inMemoryDatabaseBuilder(context.getApplicationContext(), LostlyDatabase.class)
                .addCallback(SEED_CATEGORIES)
                .allowMainThreadQueries()
                .build();
    }

    /** Makes sure every key in Categories.KEYS has a row, on first creation and on every open. */
    private static final Callback SEED_CATEGORIES = new Callback() {
        @Override
        public void onOpen(@NonNull SupportSQLiteDatabase db) {
            super.onOpen(db);
            db.beginTransaction();
            try {
                for (CategoryEntity row : CategorySeed.rows()) {
                    db.execSQL(CategorySeed.INSERT_SQL, CategorySeed.args(row));
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    };
}
