package com.lostly.campus.feature.matches;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

/**
 * Asks for the notification permission (Android 13+; older versions allow notifications from the start).
 * Create it as a field of the fragment: a permission request must be registered before the fragment starts.
 */
public final class MatchPermission {
    private static final String KEY_ASKED = "asked";

    private final Fragment fragment;
    private final ActivityResultLauncher<String> request;

    /** {@code onAnswer} runs after the student answers the question. */
    public MatchPermission(@NonNull Fragment fragment, @NonNull Runnable onAnswer) {
        this.fragment = fragment;
        request = fragment.registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            if (granted) MatchAlerts.checkLocal(fragment.requireContext());
            onAnswer.run();
        });
    }

    /** After a lost report is posted, when an alert makes sense: asks once and never nags. */
    public void askOnce() {
        if (!MatchAlerts.enabled(fragment.requireContext()) && !asked()) ask();
    }

    /** The "Notify me about matches" button: asks, or opens the phone's settings when Android no longer lets us ask. */
    public void turnOn() {
        boolean canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && (!asked() || fragment.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS));
        if (canAsk) {
            ask();
            return;
        }
        Context context = fragment.requireContext();
        fragment.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName()));
    }

    private void ask() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        MatchAlerts.prefs(fragment.requireContext()).edit().putBoolean(KEY_ASKED, true).apply();
        request.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private boolean asked() {
        return MatchAlerts.prefs(fragment.requireContext()).getBoolean(KEY_ASKED, false);
    }
}
