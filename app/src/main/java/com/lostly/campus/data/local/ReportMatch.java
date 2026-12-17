package com.lostly.campus.data.local;

/** One row of the possible-matches query: one of my lost reports and a found report that may be it. */
public class ReportMatch {
    public String lostId;
    public String lostTitle;
    public String foundId;
    public String foundTitle;
    public String foundLocation;
    public String foundDate;
    public String categoryKey;
}
