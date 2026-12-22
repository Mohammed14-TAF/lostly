package com.lostly.campus.feature.admin;

import android.content.Context;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.feature.account.Session;

/**
 * "Delete post (moderator)" for a report details screen, in one line:
 * <pre>AdminDeleteButton.attach(this, binding.adminDeleteButton, reportId);</pre>
 * The button stays hidden unless the signed-in user is a moderator (one read of admins/{uid}). Tapping it asks
 * first, then deletes the report for everyone and closes the sheet. The lists update by themselves.
 */
public final class AdminDeleteButton {
    private AdminDeleteButton() { }

    public static void attach(@NonNull Fragment fragment, @NonNull MaterialButton button, @Nullable String reportId) {
        button.setVisibility(View.GONE);
        FirebaseUser user = Session.currentUser(fragment.requireContext());
        if (reportId == null || reportId.trim().isEmpty() || user == null) return;
        AdminRepository repository = new AdminRepository();
        repository.isAdmin(user.getUid()).addOnCompleteListener(task -> {
            if (!fragment.isAdded() || fragment.getView() == null) return;
            if (task.isSuccessful() && Boolean.TRUE.equals(task.getResult())) button.setVisibility(View.VISIBLE);
        });
        button.setOnClickListener(v -> new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(R.string.admin_delete_title)
                .setMessage(R.string.admin_delete_message)
                .setNegativeButton(R.string.admin_delete_cancel, null)
                .setPositiveButton(R.string.admin_delete_confirm, (dialog, which) -> delete(fragment, button, repository, reportId))
                .show());
    }

    private static void delete(Fragment fragment, MaterialButton button, AdminRepository repository, String reportId) {
        button.setEnabled(false);
        Context appContext = fragment.requireContext().getApplicationContext();
        repository.deletePost(reportId).addOnCompleteListener(task -> {
            Toast.makeText(appContext, task.isSuccessful() ? R.string.admin_delete_done : R.string.admin_delete_failed,
                    Toast.LENGTH_LONG).show();
            if (!fragment.isAdded()) return;
            if (task.isSuccessful() && fragment instanceof DialogFragment) {
                ((DialogFragment) fragment).dismissAllowingStateLoss();
            } else {
                button.setEnabled(true);
            }
        });
    }
}
