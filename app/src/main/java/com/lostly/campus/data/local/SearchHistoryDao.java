package com.lostly.campus.data.local;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Transaction;
import java.util.List;

/**
 * The student's recent searches. record and clear write, so run them on
 * {@code LostlyDatabase.WRITE_EXECUTOR}; recent can be observed from a screen.
 */
@Dao
public interface SearchHistoryDao {
    /** Only the newest this many searches are kept. */
    int MAX_ROWS = 50;

    /**
     * LEFT JOIN of search_history (h) with categories (c). A search made with "All" has a null
     * category_key and so no matching categories row; a LEFT JOIN keeps such searches (with null
     * category names), where an INNER JOIN would drop them from the list.
     */
    String RECENT_SQL = "SELECT h.id AS id, h.\"query\" AS \"query\", h.category_key AS categoryKey, "
            + "c.name_en AS categoryNameEn, c.name_tr AS categoryNameTr, c.name_ar AS categoryNameAr "
            + "FROM search_history h "
            + "LEFT JOIN categories c ON c.key = h.category_key "
            + "ORDER BY h.searched_at DESC, h.id DESC "
            + "LIMIT :limit";

    /**
     * Remembers a search in one transaction: deletes the older rows in {@code sameIds} (the same
     * search, found by the caller with the app's own text matching), adds the new row, then keeps
     * only the newest {@link #MAX_ROWS}. A null {@code categoryKey} means "no category".
     */
    @Transaction
    default void record(String query, @Nullable String categoryKey, long searchedAt, List<Long> sameIds) {
        deleteByIds(sameIds);
        insert(query, categoryKey, searchedAt);
        keepNewest(MAX_ROWS);
    }

    /** The saved searches of one category (null = no category), to find the ones that match a new search. */
    // "IS" (not "=") so that a null category matches a null category.
    @Query("SELECT * FROM search_history WHERE category_key IS :categoryKey")
    List<SearchHistoryEntity> withCategory(@Nullable String categoryKey);

    /** Updates by itself whenever the history changes. */
    @Query(RECENT_SQL)
    LiveData<List<SearchHistoryRow>> recent(int limit);

    @Query("DELETE FROM search_history")
    void clear();

    @Query("DELETE FROM search_history WHERE id IN (:ids)")
    void deleteByIds(List<Long> ids);

    @Query("INSERT INTO search_history (\"query\", category_key, searched_at) VALUES (:query, :categoryKey, :searchedAt)")
    void insert(String query, @Nullable String categoryKey, long searchedAt);

    @Query("DELETE FROM search_history WHERE id NOT IN "
            + "(SELECT id FROM search_history ORDER BY searched_at DESC, id DESC LIMIT :keep)")
    void keepNewest(int keep);
}
