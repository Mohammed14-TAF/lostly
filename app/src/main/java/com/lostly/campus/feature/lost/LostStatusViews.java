package com.lostly.campus.feature.lost;

import android.content.res.ColorStateList;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import com.google.android.material.color.MaterialColors;
import com.lostly.campus.R;
import com.lostly.campus.ui.CategoryUi;

/**
 * The category icon and Open/Returned badge of a lost report, the same on a card and in the details sheet.
 * Open: green icon on a pale green circle, green badge. Returned: the icon in a plain ring and an outlined badge,
 * so the two differ by shape and words too, not only by colour.
 */
final class LostStatusViews {
    private LostStatusViews() { }

    static void show(ImageView icon, TextView badge, @Nullable String category, boolean returned) {
        icon.setImageResource(CategoryUi.icon(category));
        icon.setBackgroundResource(returned ? R.drawable.bg_lost_icon_returned : R.drawable.bg_category_icon);
        icon.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(icon, returned
                ? com.google.android.material.R.attr.colorOnSurface
                : com.google.android.material.R.attr.colorPrimary)));

        int label = returned ? R.string.lost_status_returned : R.string.lost_status_open;
        badge.setText(label);
        badge.setContentDescription(badge.getContext().getString(R.string.lost_status, badge.getContext().getString(label)));
        badge.setBackgroundResource(returned ? R.drawable.bg_lost_status_returned : R.drawable.bg_lost_status_open);
        badge.setTextColor(MaterialColors.getColor(badge, returned
                ? com.google.android.material.R.attr.colorOnSurface
                : com.google.android.material.R.attr.colorOnPrimary));
    }
}
