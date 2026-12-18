package com.lostly.campus.feature.saved;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.lostly.campus.R;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.data.local.SavedReportDao;

/**
 * A "Save" / "Saved" bookmark button for any report details screen, in one line.
 *
 * <p>How to use it (for example on the Lost details screen): put a {@code MaterialButton} in the layout,
 * then call this once in {@code onViewCreated}, after the view exists:
 * <pre>SaveReportButton.attach(this, binding.saveButton, reportId);</pre>
 * It shows "Save" or "Saved" with a bookmark icon, toggles when tapped, runs the database writes on
 * {@code LostlyDatabase.WRITE_EXECUTOR} and follows the database, so the button is right after rotation
 * and when the report is removed from the Saved screen. Nothing needs to be removed in onDestroyView.
 * A null or blank {@code reportId} hides the button. If the report is not in the local database yet,
 * it shows "Couldn't save this report yet. Try again in a moment."
 */
public final class SaveReportButton {
    private SaveReportButton() { }

    public static void attach(@NonNull Fragment fragment, @NonNull MaterialButton button, @Nullable String reportId) {
        if (reportId == null || reportId.trim().isEmpty()) {
            button.setVisibility(View.GONE);
            return;
        }
        Context appContext = fragment.requireContext().getApplicationContext();
        SavedReportDao dao = LostlyDatabase.get(appContext).savedReports();
        boolean[] saved = {false};
        dao.isSaved(reportId).observe(fragment.getViewLifecycleOwner(), isSaved -> {
            saved[0] = Boolean.TRUE.equals(isSaved);
            show(button, saved[0]);
        });
        button.setOnClickListener(v -> LostlyDatabase.WRITE_EXECUTOR.execute(() -> toggle(appContext, dao, reportId, saved[0])));
    }

    private static void show(MaterialButton button, boolean saved) {
        button.setText(saved ? R.string.saved_button_saved : R.string.saved_button_save);
        button.setIconResource(saved ? R.drawable.ic_saved_bookmark : R.drawable.ic_saved_bookmark_outline);
    }

    private static void toggle(Context context, SavedReportDao dao, String reportId, boolean saved) {
        try {
            if (saved) dao.unsave(reportId);
            else dao.save(reportId, System.currentTimeMillis());
        } catch (SQLiteConstraintException reportNotLocalYet) {
            new Handler(Looper.getMainLooper()).post(
                    () -> Toast.makeText(context, R.string.saved_error_not_ready, Toast.LENGTH_LONG).show());
        }
    }
}
