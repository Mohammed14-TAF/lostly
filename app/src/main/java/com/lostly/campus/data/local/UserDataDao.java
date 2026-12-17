package com.lostly.campus.data.local;

import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Transaction;

/** Removes everything this phone keeps for the signed-in student. Categories stay. */
@Dao
public abstract class UserDataDao {
    @Query("DELETE FROM saved_reports")
    public abstract void deleteSavedReports();

    @Query("DELETE FROM search_history")
    public abstract void deleteSearchHistory();

    @Query("DELETE FROM reports")
    public abstract void deleteReports();

    /** Called on sign-out, so the next student on this phone starts clean. */
    @Transaction
    public void clearAll() {
        deleteSavedReports();
        deleteSearchHistory();
        deleteReports();
    }
}
