package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.lostly.campus.data.ItemRepository;
import java.util.function.Supplier;

/**
 * Keeps the Lost list's reports across screen rotation, and deletes the user's own reports or marks
 * them returned.
 */
public class LostListViewModel extends ViewModel {
    enum Status { IDLE, WORKING, DONE, FAILED }

    /** How one kind of change is going. Each kind has its own, so their messages do not mix. */
    static final class Change {
        private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
        /** Writes the server has not answered yet. Offline there can be several, so a new one is never ignored. */
        private int pending;

        @NonNull LiveData<Status> status() { return status; }

        private void start(Supplier<Task<Void>> write) {
            pending++;
            status.setValue(Status.WORKING);
            try {
                write.get().addOnCompleteListener(task -> finish(task.isSuccessful()));
            } catch (RuntimeException error) {
                finish(false);
            }
        }

        private void finish(boolean saved) {
            pending--;
            if (!saved) status.setValue(Status.FAILED);
            else if (pending == 0) status.setValue(Status.DONE);
        }

        /** Call after showing DONE or FAILED, so the message is not shown again after rotation. */
        void resultShown() {
            status.setValue(Status.IDLE);
        }
    }

    private final Change deleting = new Change();
    private final Change markingReturned = new Change();
    /** Created on the first change, for the same reason as {@link #reports}. */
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

    @NonNull Change deleting() { return deleting; }

    @NonNull Change markingReturned() { return markingReturned; }

    /**
     * Deletes a report the signed-in user owns; the Firestore rules reject anyone else. The card leaves the
     * list at once, through the listener, and comes back if the server refuses.
     */
    void delete(@NonNull String reportId) {
        deleting.start(() -> repository().delete(reportId));
    }

    /**
     * Marks a report the signed-in user owns as returned; the app has no way back. The card changes at once,
     * through the listener, and changes back if the server refuses.
     */
    void markReturned(@NonNull String reportId) {
        markingReturned.start(() -> repository().markReturned(reportId));
    }

    private ItemRepository repository() {
        if (repository == null) repository = new ItemRepository();
        return repository;
    }
}
