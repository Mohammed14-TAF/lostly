package com.lostly.campus.feature.found;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.data.ReportOptions;

/** Shared state of the Found tab (list or form shown, filters, picked values, saving); survives rotation so nothing is sent twice. */
public class FoundViewModel extends ViewModel {
    public enum Status { IDLE, SAVING, SAVED, FAILED, SIGNED_OUT }

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private boolean clearFormPending;
    @Nullable private String failureMessage;

    /** Picked values that are not plain text, kept here so rotation does not lose them. */
    String categoryKey = "";
    String eventDate = "";
    /** The place dropdown's choice: a CampusPlaces key, CampusPlaces.OTHER or "". */
    String placeChoice = "";
    /** The "Show my email" checkbox; unticked by default. */
    boolean shareEmail;
    /** "I left it at a drop-off point" is chosen; false means "I'm keeping it" (the default). */
    boolean dropoff;
    /** The drop-off place dropdown's choice: a CampusPlaces key, CampusPlaces.OTHER or "". */
    String dropoffChoice = "";

    /** Browse filters: search text, category key ("" = all) and the returned-items switch. Kept across rotation. */
    String searchQuery = "";
    String filterCategory = "";
    boolean hideReturned;

    /** Recent searches: whether the search box has focus, and the search recorded last (so it is not recorded twice). */
    boolean searchFocused;
    String lastRecordedQuery = "";
    String lastRecordedCategory = "";

    void forgetLastRecorded() {
        lastRecordedQuery = "";
        lastRecordedCategory = "";
    }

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

    /**
     * Saves an already-validated draft with its options (email sharing, secret question, handover).
     * Does nothing while a save is running.
     */
    public void submit(ItemDraft draft, ReportOptions options) {
        if (isSaving()) return;
        failureMessage = null;
        status.setValue(Status.SAVING);
        try {
            new ItemRepository().create(draft, options).addOnCompleteListener(result -> {
                if (result.isSuccessful()) {
                    categoryKey = "";
                    placeChoice = "";
                    eventDate = "";
                    shareEmail = false;
                    dropoff = false;
                    dropoffChoice = "";
                    clearFormPending = true;
                    status.setValue(Status.SAVED);
                } else {
                    fail(result.getException());
                }
            });
        } catch (IllegalStateException signedOut) {
            status.setValue(Status.SIGNED_OUT);
        } catch (RuntimeException unexpected) {
            status.setValue(Status.FAILED);
        }
    }

    /** Marks the save as failed; an IllegalStateException keeps its message (e.g. "Verify your email before sharing it."). */
    private void fail(@Nullable Exception error) {
        failureMessage = error instanceof IllegalStateException ? error.getMessage() : null;
        status.setValue(Status.FAILED);
    }

    /** Why the last save failed, when the repository said so; null means "show the general error". */
    @Nullable
    String failureMessage() { return failureMessage; }

    /** True once after a successful save, so the form is cleared only once (not again after rotation). */
    boolean takeClearForm() {
        boolean pending = clearFormPending;
        clearFormPending = false;
        return pending;
    }
}
