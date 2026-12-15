package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.lostly.campus.data.ItemRepository;

/** Keeps the Lost list's reports across screen rotation and deletes the user's own reports. */
public class LostListViewModel extends ViewModel {
    enum DeleteStatus { IDLE, WORKING, DELETED, FAILED }

    private final MutableLiveData<DeleteStatus> deleteStatus = new MutableLiveData<>(DeleteStatus.IDLE);
    /** Deletes the server has not answered yet. Offline there can be several, so a new one is never ignored. */
    private int pendingDeletes;
    /** Created on the first delete, for the same reason as {@link #reports}. */
    private ItemRepository repository;

    /** Created on first use: it reaches Firestore, which needs Firebase to be configured. */
    private LostReportsLiveData reports;

    @NonNull
    LiveData<LostListState> reports() {
        if (reports == null) reports = new LostReportsLiveData();
        return reports;
    }

    void retry() {
        if (reports != null) reports.retry();
    }

    @NonNull LiveData<DeleteStatus> deleteStatus() { return deleteStatus; }

    /**
     * Deletes a report the signed-in user owns; the Firestore rules reject anyone else. The card leaves the
     * list at once, through the listener, and comes back if the server refuses.
     */
    void delete(@NonNull String reportId) {
        pendingDeletes++;
        deleteStatus.setValue(DeleteStatus.WORKING);
        try {
            if (repository == null) repository = new ItemRepository();
            repository.delete(reportId).addOnCompleteListener(task -> finishDelete(task.isSuccessful()));
        } catch (RuntimeException error) {
            finishDelete(false);
        }
    }

    private void finishDelete(boolean deleted) {
        pendingDeletes--;
        if (!deleted) deleteStatus.setValue(DeleteStatus.FAILED);
        else if (pendingDeletes == 0) deleteStatus.setValue(DeleteStatus.DELETED);
    }

    /** Call after showing DELETED or FAILED, so the message is not shown again after rotation. */
    void deleteResultShown() {
        deleteStatus.setValue(DeleteStatus.IDLE);
    }
}
