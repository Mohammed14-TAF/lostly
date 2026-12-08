package com.lostly.campus.feature.found;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.ItemRepository;

/**
 * Saves a found report and keeps the form's picked values. It survives screen rotation,
 * so a report that is already being saved is never sent twice.
 */
public class FoundViewModel extends ViewModel {
    public enum Status { IDLE, SAVING, SAVED, FAILED, SIGNED_OUT }

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private boolean clearFormPending;

    /** Picked values that are not plain text, kept here so rotation does not lose them. */
    String categoryKey = "";
    String eventDate = "";

    /** True for "Browse" (the list), false for "Report found item" (the form). Kept across rotation. */
    boolean browsing = true;

    public LiveData<Status> status() { return status; }

    public boolean isSaving() { return status.getValue() == Status.SAVING; }

    /** Saves an already-validated draft. Does nothing while a save is running. */
    public void submit(ItemDraft draft) {
        if (isSaving()) return;
        status.setValue(Status.SAVING);
        try {
            new ItemRepository().create(draft).addOnCompleteListener(result -> {
                if (result.isSuccessful()) {
                    categoryKey = "";
                    eventDate = "";
                    clearFormPending = true;
                    status.setValue(Status.SAVED);
                } else {
                    status.setValue(Status.FAILED);
                }
            });
        } catch (IllegalStateException signedOut) {
            status.setValue(Status.SIGNED_OUT);
        } catch (RuntimeException unexpected) {
            status.setValue(Status.FAILED);
        }
    }

    /** True once after a successful save, so the form is cleared only once (not again after rotation). */
    boolean takeClearForm() {
        boolean pending = clearFormPending;
        clearFormPending = false;
        return pending;
    }
}
