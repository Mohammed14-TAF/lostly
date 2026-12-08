package com.lostly.campus.feature.found;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.ItemRepository;

/** Shared state of the Found tab (list or form shown, filters, picked values, saving); survives rotation so nothing is sent twice. */
public class FoundViewModel extends ViewModel {
    public enum Status { IDLE, SAVING, SAVED, FAILED, SIGNED_OUT }

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private boolean clearFormPending;

    /** Picked values that are not plain text, kept here so rotation does not lose them. */
    String categoryKey = "";
    String eventDate = "";

    /** Browse filters: search text, category key ("" = all) and the returned-items switch. Kept across rotation. */
    String searchQuery = "";
    String filterCategory = "";
    boolean hideReturned;

    /** Puts every Browse filter back to its default. */
    void clearFilters() {
        searchQuery = "";
        filterCategory = "";
        hideReturned = false;
    }

    /** True for "Browse" (the list), false for "Report found item" (the form). Kept across rotation. */
    private final MutableLiveData<Boolean> browsing = new MutableLiveData<>(true);

    public LiveData<Status> status() { return status; }

    public boolean isSaving() { return status.getValue() == Status.SAVING; }

    LiveData<Boolean> browsing() { return browsing; }

    boolean isBrowsing() { return Boolean.TRUE.equals(browsing.getValue()); }

    /** Switches between the list and the form. Ignores repeats, so the toggle and observer cannot loop. */
    void setBrowsing(boolean value) {
        if (isBrowsing() != value) browsing.setValue(value);
    }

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
