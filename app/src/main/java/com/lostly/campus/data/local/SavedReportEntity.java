package com.lostly.campus.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

/** A report the signed-in student saved on this phone. Deleting the report deletes the save too. */
@Entity(
        tableName = "saved_reports",
        foreignKeys = @ForeignKey(
                entity = ReportEntity.class,
                parentColumns = "id",
                childColumns = "report_id",
                onDelete = ForeignKey.CASCADE))
public class SavedReportEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "report_id")
    public String reportId;

    /** When it was saved, in milliseconds. */
    @ColumnInfo(name = "saved_at")
    public long savedAt;

    /** Optional private note, never sent to Firestore. */
    @Nullable
    @ColumnInfo(name = "note")
    public String note;

    public SavedReportEntity(@NonNull String reportId, long savedAt, @Nullable String note) {
        this.reportId = reportId;
        this.savedAt = savedAt;
        this.note = note;
    }
}
