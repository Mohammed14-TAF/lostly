package com.lostly.campus.ui;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.lostly.campus.R;
import com.lostly.campus.data.local.CategoryEntity;
import com.lostly.campus.data.local.CategorySeed;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.saved.SavedReportText;
import com.lostly.campus.data.Categories;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * How a category key looks on screen: its icon and its name in the app's language. Plain Java, so it runs in unit tests.
 * The names come from CategorySeed, the same rows the local database holds, so lists, forms, Saved and Stats always agree.
 */
public final class CategoryUi {
    private static final Map<String, CategoryEntity> ROWS = new HashMap<>();
    static {
        for (CategoryEntity row : CategorySeed.rows()) ROWS.put(row.key, row);
    }

    private CategoryUi() { }

    /** The icon of a category key; an unknown or missing key gets the "other" icon. */
    @DrawableRes
    public static int icon(@Nullable String key) {
        if (key == null) return R.drawable.ic_category_other;
        switch (key) {
            case "electronics": return R.drawable.ic_category_electronics;
            case "keys": return R.drawable.ic_category_keys;
            case "cards": return R.drawable.ic_category_cards;
            case "wallet": return R.drawable.ic_category_wallet;
            case "bags": return R.drawable.ic_category_bags;
            case "books": return R.drawable.ic_category_books;
            case "clothing": return R.drawable.ic_category_clothing;
            case "accessories": return R.drawable.ic_category_accessories;
            default: return R.drawable.ic_category_other;
        }
    }

    /**
     * "bags" becomes "Bags", "Çantalar" or "حقائب" for English, Turkish or Arabic (any other language gets English).
     * A key outside Categories.KEYS falls back to ReportLabels.category ("Phone" stays "Phone"); empty becomes "".
     */
    @NonNull
    public static String label(@Nullable String key, @NonNull Locale locale) {
        CategoryEntity row = row(key);
        if (row == null) return ReportLabels.category(key);
        return SavedReportText.categoryName(locale, row.nameEn, row.nameTr, row.nameAr);
    }

    /** The names of all Categories.KEYS in that order, for a category picker: position i is key i. */
    @NonNull
    public static List<String> labels(@NonNull Locale locale) {
        List<String> labels = new ArrayList<>();
        for (String key : Categories.KEYS) labels.add(label(key, locale));
        return labels;
    }

    /** The English, Turkish and Arabic names in one text, for search: "Bags Çantalar حقائب". Unknown keys give "". */
    @NonNull
    public static String allNames(@Nullable String key) {
        CategoryEntity row = row(key);
        return row == null ? "" : row.nameEn + " " + row.nameTr + " " + row.nameAr;
    }

    @Nullable
    private static CategoryEntity row(@Nullable String key) {
        return key == null ? null : ROWS.get(key.trim());
    }
}
