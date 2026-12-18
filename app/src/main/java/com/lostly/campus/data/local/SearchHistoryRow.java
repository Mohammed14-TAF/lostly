package com.lostly.campus.data.local;

import androidx.annotation.Nullable;

/** One recent search with its category names; the category fields are null for a search without a category. */
public class SearchHistoryRow {
    public long id;
    public String query;
    @Nullable
    public String categoryKey;
    @Nullable
    public String categoryNameEn;
    @Nullable
    public String categoryNameTr;
    @Nullable
    public String categoryNameAr;
}
