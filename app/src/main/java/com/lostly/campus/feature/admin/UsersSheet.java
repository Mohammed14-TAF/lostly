package com.lostly.campus.feature.admin;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.FragmentManager;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.ui.BottomSheets;
import java.util.List;

/**
 * Admins only: the users who opened the app, with their roles, and "Make moderator" / "Remove moderator".
 * Built in code (no layout file). firestore.rules refuses these reads and writes for anyone but an admin.
 */
public class UsersSheet extends BottomSheetDialogFragment {
    static final String TAG = "admin_users";

    @Nullable private LinearLayout list;
    @Nullable private TextView message;

    /** Opens the sheet unless one is already open. */
    static void show(@NonNull FragmentManager manager) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        new UsersSheet().showNow(manager, TAG);
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        Context context = requireContext();
        int padding = getResources().getDimensionPixelSize(R.dimen.space_md);
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(context);
        title.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6);
        title.setText(R.string.admin_users_title);
        column.addView(title);

        message = new TextView(context);
        message.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2);
        message.setPadding(0, padding / 2, 0, padding / 2);
        column.addView(message);

        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        column.addView(list);

        NestedScrollView scroll = new NestedScrollView(context);
        scroll.addView(column);
        return scroll;
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheets.openFully(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        load();
    }

    @Override
    public void onDestroyView() {
        list = null;
        message = null;
        super.onDestroyView();
    }

    private void load() {
        if (list == null || message == null) return;
        FirebaseUser me = Session.currentUser(requireContext());
        if (me == null) {
            dismissAllowingStateLoss();
            return;
        }
        String myUid = me.getUid();
        message.setText(R.string.admin_users_loading);
        list.removeAllViews();
        AdminRepository repository = new AdminRepository();
        repository.users().addOnCompleteListener(task -> {
            if (list == null || message == null || !isAdded()) return;
            if (!task.isSuccessful() || task.getResult() == null) {
                message.setText(R.string.admin_users_error);
                return;
            }
            show(repository, myUid, task.getResult());
        });
    }

    private void show(AdminRepository repository, String myUid, List<Roles.Person> people) {
        if (list == null || message == null) return;
        list.removeAllViews();
        message.setText(people.isEmpty() ? R.string.admin_users_empty : R.string.admin_users_hint);
        for (Roles.Person person : people) list.addView(row(repository, myUid, person));
    }

    private View row(AdminRepository repository, String myUid, Roles.Person person) {
        Context context = requireContext();
        int padding = getResources().getDimensionPixelSize(R.dimen.space_sm);
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, padding, 0, padding);

        TextView email = new TextView(context);
        email.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body1);
        email.setText(name(person));
        email.setTextIsSelectable(true);
        row.addView(email);

        TextView role = new TextView(context);
        role.setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2);
        role.setText(roleLabel(person.role, myUid.equals(person.uid)));
        row.addView(role);

        Roles.Action action = Roles.actionFor(Roles.Role.ADMIN, myUid, person);
        if (action != Roles.Action.NONE) {
            MaterialButton button = new MaterialButton(context, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setText(action == Roles.Action.PROMOTE ? R.string.admin_promote : R.string.admin_demote);
            button.setOnClickListener(v -> confirm(repository, myUid, person, action, button));
            row.addView(button, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return row;
    }

    private void confirm(AdminRepository repository, String myUid, Roles.Person person, Roles.Action action,
                         MaterialButton button) {
        boolean promote = action == Roles.Action.PROMOTE;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(promote ? R.string.admin_promote_title : R.string.admin_demote_title, name(person)))
                .setMessage(promote ? R.string.admin_promote_message : R.string.admin_demote_message)
                .setNegativeButton(R.string.admin_delete_cancel, null)
                .setPositiveButton(promote ? R.string.admin_promote : R.string.admin_demote,
                        (dialog, which) -> change(repository, myUid, person, promote, button))
                .show();
    }

    private void change(AdminRepository repository, String myUid, Roles.Person person, boolean promote,
                        MaterialButton button) {
        button.setEnabled(false);
        Context appContext = requireContext().getApplicationContext();
        Task<Void> write = promote ? repository.promote(person.uid, myUid) : repository.demote(person.uid);
        write.addOnCompleteListener(task -> {
            if (!task.isSuccessful()) Toast.makeText(appContext, R.string.admin_role_failed, Toast.LENGTH_LONG).show();
            load();
        });
    }

    private String name(Roles.Person person) {
        return person.email.isEmpty() ? person.uid : person.email;
    }

    private String roleLabel(Roles.Role role, boolean self) {
        String label = getString(role == Roles.Role.ADMIN ? R.string.admin_role_admin
                : role == Roles.Role.MODERATOR ? R.string.admin_role_moderator : R.string.admin_role_student);
        return self ? getString(R.string.admin_role_you, label) : label;
    }
}
