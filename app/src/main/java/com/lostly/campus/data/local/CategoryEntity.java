package com.lostly.campus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** One row of the local "categories" table: a key from Categories.KEYS and its names in three languages. */
@Entity(tableName = "categories")
public class CategoryEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "key")
    public String key;

    @NonNull
    @ColumnInfo(name = "name_en")
    public String nameEn;

    @NonNull
    @ColumnInfo(name = "name_tr")
    public String nameTr;

    @NonNull
    @ColumnInfo(name = "name_ar")
    public String nameAr;

    /** Drawable name for the category icon, filled in later by the frontend work; null means the default icon. */
    @Nullable
    @ColumnInfo(name = "icon")
    public String icon;

    /** Position in Categories.KEYS, so lists keep the team's order. */
    @ColumnInfo(name = "sort_order")
    public int sortOrder;

    public CategoryEntity(@NonNull String key, @NonNull String nameEn, @NonNull String nameTr,
                          @NonNull String nameAr, @Nullable String icon, int sortOrder) {
        this.key = key;
        this.nameEn = nameEn;
        this.nameTr = nameTr;
        this.nameAr = nameAr;
        this.icon = icon;
        this.sortOrder = sortOrder;
    }
}
