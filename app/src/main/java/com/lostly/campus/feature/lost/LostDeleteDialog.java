package com.lostly.campus.feature.lost;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lostly.campus.R;

/**
 * Asks before deleting a report. A DialogFragment, so the question stays open after screen rotation.
 * Only "Delete" sends {@link #RESULT_CONFIRMED}, with the report's ID in {@link #REPORT_ID}.
 */
public class LostDeleteDialog extends DialogFragment {
    static final String RESULT_CONFIRMED = "lost_delete_confirmed";
    static final String REPORT_ID = "report_id";
    private static final String REPORT_TITLE = "report_title";
    private static final String TAG = "lost_delete_dialog";

    /** Shows the question once, even after a quick double tap. */
    static void show(@NonNull FragmentManager manager, @NonNull LostReport report) {
        if (manager.findFragmentByTag(TAG) != null) return;
        Bundle arguments = new Bundle();
        arguments.putString(REPORT_ID, report.id);
        arguments.putString(REPORT_TITLE, report.title);
        LostDeleteDialog dialog = new LostDeleteDialog();
        dialog.setArguments(arguments);
        dialog.showNow(manager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        Bundle arguments = requireArguments();
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.lost_delete_title)
                .setMessage(getString(R.string.lost_delete_message, arguments.getString(REPORT_TITLE, "")))
                .setNegativeButton(R.string.lost_delete_cancel, null)
                .setPositiveButton(R.string.lost_delete, (dialog, button) ->
                        getParentFragmentManager().setFragmentResult(RESULT_CONFIRMED, arguments))
                .create();
    }
}
