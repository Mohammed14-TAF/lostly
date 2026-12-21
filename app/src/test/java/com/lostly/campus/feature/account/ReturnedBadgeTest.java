package com.lostly.campus.feature.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.R;
import org.junit.Test;

public class ReturnedBadgeTest {
    @Test public void onlyReturnedFoundReportsCount() {
        assertTrue(ReturnedBadge.counts("found", "returned"));
        assertFalse(ReturnedBadge.counts("found", "open"));
        assertFalse(ReturnedBadge.counts("lost", "returned"));
        assertFalse(ReturnedBadge.counts(null, null));
    }

    @Test public void tiersStartAtOneThreeAndFive() {
        int one = R.string.badge_tier_1;
        int three = R.string.badge_tier_2;
        int five = R.string.badge_tier_3;
        int[] names = {0, one, one, three, three, five, five};
        for (int count = 0; count < names.length; count++) assertEquals(names[count], ReturnedBadge.tierName(count));
    }
}
