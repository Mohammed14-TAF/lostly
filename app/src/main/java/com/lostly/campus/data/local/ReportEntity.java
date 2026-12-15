package com.lostly.campus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Local read copy of one Firestore report (collection "items"). Firestore stays the source of truth:
 * reports are written through ItemRepository and copied here by the sync. contactEmail is never stored locally.
 */
@Entity(
        tableName = "reports",
        foreignKeys = @ForeignKey(
                entity = CategoryEntity.class,
                parentColumns = "key",
                childColumns = "category_key"),
        indices = {
                @Index("category_key"),
                @Index("owner_id"),
                @Index({"type", "status"})
        })
public class ReportEntity {
    /** The Firestore document id. */
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "id")
    public String id;

    @NonNull
    @ColumnInfo(name = "owner_id")
    public String ownerId;

    /** "lost" or "found". */
    @NonNull
    @ColumnInfo(name = "type")
    public String type;

    @NonNull
    @ColumnInfo(name = "title")
    public String title;

    @NonNull
    @ColumnInfo(name = "description")
    public String description;

    /** A key from Categories.KEYS; unknown keys are stored as "other" so the foreign key always holds. */
    @NonNull
    @ColumnInfo(name = "category_key")
    public String categoryKey;

    @NonNull
    @ColumnInfo(name = "location")
    public String location;

    /** YYYY-MM-DD, as in Firestore, so SQLite's julianday() can compare dates. */
    @NonNull
    @ColumnInfo(name = "event_date")
    public String eventDate;

    /** "open" or "returned". */
    @NonNull
    @ColumnInfo(name = "status")
    public String status;

    /** Server time in milliseconds; null for a moment after posting, until Firestore fills it in. */
    @Nullable
    @ColumnInfo(name = "created_at")
    public Long createdAt;

    public ReportEntity(@NonNull String id, @NonNull String ownerId, @NonNull String type, @NonNull String title,
                        @NonNull String description, @NonNull String categoryKey, @NonNull String location,
                        @NonNull String eventDate, @NonNull String status, @Nullable Long createdAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.type = type;
        this.title = title;
        this.description = description;
        this.categoryKey = categoryKey;
        this.location = location;
        this.eventDate = eventDate;
        this.status = status;
        this.createdAt = createdAt;
    }
}
