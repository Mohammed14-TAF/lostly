package com.lostly.campus.feature.lost;

import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lostly.campus.R;

/**
 * Asks before a change that cannot be undone: deleting a report or marking it returned. A DialogFragment,
 * so the question stays open after screen rotation. Only the confirm button sends a fragment result: the
 * key is {@link Action#resultKey()} and the report's ID is in {@link #REPORT_ID}.
 */
public class LostConfirmDialog extends DialogFragment {
    enum Action {
        DELETE(R.string.lost_delete_title, R.string.lost_delete_message, R.string.lost_delete),
        MARK_RETURNED(R.string.lost_mark_title, R.string.lost_mark_message, R.string.lost_mark_returned);

        @StringRes private final int title;
        /** Has one placeholder: the report's title. */
        @StringRes private final int message;
        @StringRes private final int confirm;

        Action(@StringRes int title, @StringRes int message, @StringRes int confirm) {
            this.title = title;
            this.message = message;
            this.confirm = confirm;
        }

        @NonNull
        String resultKey() {
            return "lost_confirmed_" + name();
        }
    }

    static final String REPORT_ID = "report_id";
    private static final String REPORT_TITLE = "report_title";
    private static final String ACTION = "action";
    private static final String TAG = "lost_confirm_dialog";

    /** Shows one question at a time, even after a quick double tap. */
    static void show(@NonNull FragmentManager manager, @NonNull Action action, @NonNull LostReport report) {
        if (manager.findFragmentByTag(TAG) != null) return;
        Bundle arguments = new Bundle();
        arguments.putString(ACTION, action.name());
        arguments.putString(REPORT_ID, report.id);
        arguments.putString(REPORT_TITLE, report.title);
        LostConfirmDialog dialog = new LostConfirmDialog();
        dialog.setArguments(arguments);
        dialog.showNow(manager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        Bundle arguments = requireArguments();
        Action action = Action.valueOf(arguments.getString(ACTION));
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(action.title)
                .setMessage(getString(action.message, arguments.getString(REPORT_TITLE, "")))
                .setNegativeButton(R.string.lost_cancel, null)
                .setPositiveButton(action.confirm, (dialog, button) ->
                        getParentFragmentManager().setFragmentResult(action.resultKey(), arguments))
                .create();
    }
}
