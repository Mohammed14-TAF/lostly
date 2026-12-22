package com.lostly.campus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import java.util.List;

/**
 * Possible matches, with a SELF JOIN on the reports table: for each of my open lost reports,
 * the open found reports by other students in the same category, found within a few days of it.
 */
@Dao
public interface MatchDao {
    /** How many days apart a lost and a found date may be. */
    int DEFAULT_DAYS = 7;
    /** At most this many matches are shown. */
    int LIMIT = 20;

    String SQL = "SELECT l.id AS lostId, l.title AS lostTitle, "
            + "f.id AS foundId, f.title AS foundTitle, f.location AS foundLocation, "
            + "f.event_date AS foundDate, f.category_key AS categoryKey "
            + "FROM reports l "
            + "JOIN reports f ON f.category_key = l.category_key "
            + "AND f.type = 'found' AND f.status = 'open' "
            + "AND f.owner_id != l.owner_id "
            + "AND ABS(julianday(f.event_date) - julianday(l.event_date)) <= :days "
            + "WHERE l.type = 'lost' AND l.status = 'open' AND l.owner_id = :ownerId "
            + "ORDER BY l.created_at DESC, ABS(julianday(f.event_date) - julianday(l.event_date)), f.event_date DESC "
            + "LIMIT :limit";

    /** Updates by itself whenever the reports table changes. */
    @Query(SQL)
    LiveData<List<ReportMatch>> forOwner(String ownerId, int days, int limit);

    /** The same matches once, for the background check. Blocks, so call it off the main thread. */
    @Query(SQL)
    List<ReportMatch> now(String ownerId, int days, int limit);
}
