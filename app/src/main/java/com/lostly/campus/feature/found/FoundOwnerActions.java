package com.lostly.campus.feature.found;

import android.content.Context;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.lostly.campus.R;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.databinding.FragmentFoundDetailsBinding;
import java.util.function.Supplier;

/**
 * "Mark returned" and "Delete" on my own found report, as the Lost cards have. Both ask first. They follow the live
 * report, so they are right after a claim or a change on another phone. A report with a secret question has no Delete:
 * the Firestore rules keep it, because its claims would be left behind.
 * Call {@link #start} once and {@link #stop} from onDestroyView.
 */
final class FoundOwnerActions {
    private final DialogFragment sheet;
    private final FragmentFoundDetailsBinding binding;
    private final String itemId;
    private final String uid;
    private ListenerRegistration listener;
    private String title = "";

    FoundOwnerActions(@NonNull DialogFragment sheet, @NonNull FragmentFoundDetailsBinding binding,
                      @NonNull String itemId, @NonNull String uid) {
        this.sheet = sheet;
        this.binding = binding;
        this.itemId = itemId;
        this.uid = uid;
    }

    void start() {
        binding.ownerReturnedButton.setOnClickListener(v -> confirm(R.string.lost_mark_title,
                R.string.lost_mark_message, R.string.lost_mark_returned,
                () -> run(binding.ownerReturnedButton, () -> new ItemRepository().markReturned(itemId),
                        R.string.found_marked_returned, R.string.lost_mark_failed, false)));
        binding.ownerDeleteButton.setOnClickListener(v -> confirm(R.string.lost_delete_title,
                R.string.lost_delete_message, R.string.lost_delete,
                () -> run(binding.ownerDeleteButton, () -> new ItemRepository().delete(itemId),
                        R.string.found_deleted, R.string.lost_delete_failed, true)));
        listener = FirebaseFirestore.getInstance().collection("items").document(itemId)
                .addSnapshotListener((item, error) -> {
                    // On an error keep what is shown; the rules check every write anyway.
                    if (listener != null && error == null && item != null) show(item);
                });
    }

    void stop() {
        if (listener != null) listener.remove();
        listener = null;
    }

    private void show(DocumentSnapshot item) {
        String owner = item.getString("ownerId");
        title = FoundDetails.clean(item.getString("title"));
        show(binding.ownerReturnedButton, FoundDetails.canMarkReturned(owner, item.getString("status"), uid));
        show(binding.ownerDeleteButton, FoundDetails.canDelete(owner, item.getString("ownershipQuestion"), uid));
    }

    private void confirm(@StringRes int question, @StringRes int message, @StringRes int yes, Runnable change) {
        new MaterialAlertDialogBuilder(sheet.requireContext())
                .setTitle(question)
                .setMessage(sheet.getString(message, title))
                .setNegativeButton(R.string.lost_cancel, null)
                .setPositiveButton(yes, (dialog, which) -> {
                    if (listener != null) change.run();
                })
                .show();
    }

    private void run(MaterialButton button, Supplier<Task<Void>> write, @StringRes int done, @StringRes int failed,
                     boolean closeWhenDone) {
        button.setEnabled(false);
        Context context = sheet.requireContext().getApplicationContext();
        write.get().addOnCompleteListener(task -> {
            Toast.makeText(context, task.isSuccessful() ? done : failed, Toast.LENGTH_LONG).show();
            if (listener == null) return; // the sheet was closed meanwhile
            button.setEnabled(true);
            if (task.isSuccessful() && closeWhenDone) sheet.dismissAllowingStateLoss();
        });
    }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
