package com.lostly.campus.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import java.util.List;

/**
 * The student's saved reports. save, unsave and setNote write, so run them on
 * {@code LostlyDatabase.WRITE_EXECUTOR}; the LiveData queries can be observed from a screen.
 */
@Dao
public interface SavedReportDao {
    /**
     * INNER JOIN of three tables: each saved_reports row (s) is matched with its report (r) by report id,
     * and the report with its category (c) by category key. Joining gives the title, place and date
     * from reports and the three category names from categories. Newest save first.
     */
    String LIST_SQL = "SELECT s.report_id AS reportId, r.title AS title, r.type AS type, "
            + "r.location AS location, r.event_date AS eventDate, r.status AS status, "
            + "c.key AS categoryKey, c.name_en AS categoryNameEn, c.name_tr AS categoryNameTr, "
            + "c.name_ar AS categoryNameAr, s.saved_at AS savedAt, s.note AS note "
            + "FROM saved_reports s "
            + "INNER JOIN reports r ON r.id = s.report_id "
            + "INNER JOIN categories c ON c.key = r.category_key "
            + "ORDER BY s.saved_at DESC, s.report_id";

    /**
     * Saves a report with no note; does nothing if it is already saved (the note is kept).
     * Throws SQLiteConstraintException if the report is not in the local reports table yet.
     */
    @Query("INSERT OR IGNORE INTO saved_reports (report_id, saved_at, note) VALUES (:reportId, :savedAt, NULL)")
    void save(String reportId, long savedAt);

    @Query("DELETE FROM saved_reports WHERE report_id = :reportId")
    void unsave(String reportId);

    /** Updates by itself whenever a report is saved or unsaved. */
    @Query("SELECT EXISTS(SELECT 1 FROM saved_reports WHERE report_id = :reportId)")
    LiveData<Boolean> isSaved(String reportId);

    /** A null note clears it. */
    @Query("UPDATE saved_reports SET note = :note WHERE report_id = :reportId")
    void setNote(String reportId, @Nullable String note);

    @Query(LIST_SQL)
    LiveData<List<SavedReportRow>> list();
}
