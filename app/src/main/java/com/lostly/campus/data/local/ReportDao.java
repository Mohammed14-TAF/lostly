package com.lostly.campus.data.local;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;
import java.util.List;

/** Writes for the local copy of reports. Used by ReportSync; screens read through their own DAOs. */
@Dao
public interface ReportDao {
    /**
     * Inserts new rows and updates existing ones in place. Upsert (not REPLACE) on purpose:
     * REPLACE deletes the old row first, which would also delete its saved_reports row.
     */
    @Upsert
    void upsertAll(List<ReportEntity> reports);

    @Query("DELETE FROM reports WHERE id = :id")
    void deleteById(String id);

    @Query("SELECT COUNT(*) FROM reports")
    int count();

    /** How many open lost reports this student has; without one there is nothing to match. */
    @Query("SELECT COUNT(*) FROM reports WHERE owner_id = :ownerId AND type = 'lost' AND status = 'open'")
    int openLostCount(String ownerId);

    /** When the newest local report was posted (milliseconds), or null when there is none. */
    @Query("SELECT MAX(created_at) FROM reports")
    Long newestCreatedAt();

    /**
     * Local reports by other students that the latest Firestore snapshot did not include:
     * they may have been deleted while the app was closed, so ReportSync checks them.
     */
    @Query("SELECT id FROM reports WHERE owner_id != :ownerId AND id NOT IN (:knownIds) "
            + "ORDER BY created_at LIMIT :limit")
    List<String> unconfirmedIds(String ownerId, List<String> knownIds, int limit);
}
