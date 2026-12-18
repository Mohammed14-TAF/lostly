package com.lostly.campus.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import java.util.List;

/** Category statistics: how many open lost and found reports each category has. Read-only; observe it from a screen. */
@Dao
public interface StatsDao {
    /**
     * LEFT JOIN of categories (c) with reports (r). A LEFT JOIN keeps every category even when no
     * report matches, so all 9 categories appear, with 0 reports. The "open" condition is in the ON
     * clause (not in a WHERE): in a WHERE it would drop the empty categories again, because their
     * r.status is null. GROUP BY c.key folds all the reports of a category into one row, so COUNT and
     * SUM work per category. COUNT(r.id) ignores the null row of an empty category, and COALESCE turns
     * the SUM of nothing (null) into 0. Biggest category first, then the app's own category order.
     */
    String PER_CATEGORY_SQL = "SELECT c.key AS categoryKey, c.name_en AS categoryNameEn, "
            + "c.name_tr AS categoryNameTr, c.name_ar AS categoryNameAr, c.sort_order AS sortOrder, "
            + "COUNT(r.id) AS total, "
            + "COALESCE(SUM(CASE WHEN r.type = 'lost' THEN 1 ELSE 0 END), 0) AS lost, "
            + "COALESCE(SUM(CASE WHEN r.type = 'found' THEN 1 ELSE 0 END), 0) AS found "
            + "FROM categories c "
            + "LEFT JOIN reports r ON r.category_key = c.key AND r.status = 'open' "
            + "GROUP BY c.key "
            + "ORDER BY total DESC, c.sort_order";

    /** Updates by itself whenever the reports table changes. */
    @Query(PER_CATEGORY_SQL)
    LiveData<List<CategoryStatsRow>> perCategory();
}
