package com.lostly.campus.feature.account;

import android.content.res.Resources;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.StringRes;
import com.google.firebase.firestore.DocumentSnapshot;
import com.lostly.campus.R;
import java.util.List;

/**
 * "Returned N items": how many of my found reports are marked returned. Counted from the "My reports" query each
 * time, so there are no stored points to tamper with. That query holds at most MyReports.LIMIT reports.
 */
final class ReturnedBadge {
    private ReturnedBadge() { }

    static void show(TextView badge, List<DocumentSnapshot> myReports) {
        int count = 0;
        for (DocumentSnapshot report : myReports) {
            if (counts(report.getString("type"), report.getString("status"))) count++;
        }
        int name = tierName(count);
        badge.setVisibility(name == 0 ? View.GONE : View.VISIBLE);
        if (name == 0) return;
        Resources resources = badge.getResources();
        badge.setText(resources.getString(R.string.badge_with_tier,
                resources.getQuantityString(R.plurals.badge_returned, count, count), resources.getString(name)));
    }

    static boolean counts(String type, String status) {
        return "found".equals(type) && "returned".equals(status);
    }

    /** 0 = no badge; tiers start at 1, 3 and 5 returned items. */
    @StringRes
    static int tierName(int count) {
        if (count >= 5) return R.string.badge_tier_3;
        if (count >= 3) return R.string.badge_tier_2;
        return count >= 1 ? R.string.badge_tier_1 : 0;
    }
}
