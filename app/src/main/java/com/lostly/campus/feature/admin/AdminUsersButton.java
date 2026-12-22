package com.lostly.campus.feature.admin;

import android.view.View;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.feature.account.Session;

/**
 * "Users and roles" on the Account screen, shown only to an admin. Safe to call on every render: it checks the
 * role once per signed-in user (one read of admins/{uid}) and hides the button after a sign-out.
 * <pre>AdminUsersButton.attach(this, binding.adminUsersButton);</pre>
 */
public final class AdminUsersButton {
    private AdminUsersButton() { }

    public static void attach(@NonNull Fragment fragment, @NonNull MaterialButton button) {
        FirebaseUser user = Session.currentUser(fragment.requireContext());
        if (user == null) {
            button.setTag(null);
            button.setVisibility(View.GONE);
            return;
        }
        String uid = user.getUid();
        if (uid.equals(button.getTag())) return;
        button.setTag(uid);
        button.setVisibility(View.GONE);
        button.setOnClickListener(v -> UsersSheet.show(fragment.getChildFragmentManager()));
        new AdminRepository().role(uid).addOnCompleteListener(task -> {
            if (!fragment.isAdded() || fragment.getView() == null || !uid.equals(button.getTag())) return;
            boolean admin = task.isSuccessful() && task.getResult() == Roles.Role.ADMIN;
            button.setVisibility(admin ? View.VISIBLE : View.GONE);
        });
    }
}
