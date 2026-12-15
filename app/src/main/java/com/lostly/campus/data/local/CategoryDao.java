package com.lostly.campus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<CategoryEntity> categories);

    /** All categories in the team's order; updates by itself when the table changes. */
    @Query("SELECT * FROM categories ORDER BY sort_order")
    LiveData<List<CategoryEntity>> observeAll();

    /** Same list, for background code. Do not call on the main thread. */
    @Query("SELECT * FROM categories ORDER BY sort_order")
    List<CategoryEntity> getAll();

    @Query("SELECT COUNT(*) FROM categories")
    int count();
}
