package com.lostly.campus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** One search typed on this phone, optionally with the category chip that was selected. */
@Entity(
        tableName = "search_history",
        foreignKeys = @ForeignKey(
                entity = CategoryEntity.class,
                parentColumns = "key",
                childColumns = "category_key",
                onDelete = ForeignKey.SET_NULL),
        indices = @Index("category_key"))
public class SearchHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @NonNull
    @ColumnInfo(name = "query")
    public String query;

    /** Null when no category was selected. */
    @Nullable
    @ColumnInfo(name = "category_key")
    public String categoryKey;

    @ColumnInfo(name = "searched_at")
    public long searchedAt;

    public SearchHistoryEntity(@NonNull String query, @Nullable String categoryKey, long searchedAt) {
        this.query = query;
        this.categoryKey = categoryKey;
        this.searchedAt = searchedAt;
    }
}
