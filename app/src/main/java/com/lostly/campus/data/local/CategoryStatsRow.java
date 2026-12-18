package com.lostly.campus.data.local;

/** One row of the statistics list: a category with its three names and how many open reports it has. */
public class CategoryStatsRow {
    public String categoryKey;
    public String categoryNameEn;
    public String categoryNameTr;
    public String categoryNameAr;
    public int sortOrder;
    /** Open reports in this category (lost + found); 0 when it has none. */
    public int total;
    /** Open lost reports in this category. */
    public int lost;
    /** Open found reports in this category. */
    public int found;
}
