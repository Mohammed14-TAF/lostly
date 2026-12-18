package com.lostly.campus.data.local;

import androidx.annotation.Nullable;

/** One row of the saved-reports list: a saved report with its category names and the student's private note. */
public class SavedReportRow {
    public String reportId;
    public String title;
    /** "lost" or "found". */
    public String type;
    public String location;
    /** YYYY-MM-DD. */
    public String eventDate;
    /** "open" or "returned". */
    public String status;
    public String categoryKey;
    public String categoryNameEn;
    public String categoryNameTr;
    public String categoryNameAr;
    /** When it was saved, in milliseconds. */
    public long savedAt;
    @Nullable
    public String note;
}
