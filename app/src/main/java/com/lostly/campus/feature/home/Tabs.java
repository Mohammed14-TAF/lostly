package com.lostly.campus.feature.home;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.lostly.campus.R;

/**
 * Switches the bottom navigation from any screen, without editing MainActivity.
 * Example: {@code Tabs.open(this, R.id.nav_account)} sends a signed-out user to sign in.
 */
public final class Tabs {
    private Tabs() { }

    public static void open(@NonNull Fragment from, @IdRes int tabId) {
        BottomNavigationView navigation = from.requireActivity().findViewById(R.id.navigation);
        if (navigation != null) navigation.setSelectedItemId(tabId);
    }
}
