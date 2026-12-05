package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.ItemRepository;

/** Posts a lost report and remembers the form choices (category, date) across screen rotation. */
public class LostFormViewModel extends ViewModel {
    public enum Status { IDLE, WORKING, SUCCESS, ERROR }

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private String categoryKey = "";
    private String eventDate = "";

    /**
     * Created only when posting. ItemRepository connects to Firestore as soon as it is built,
     * which crashes when Firebase is not configured, so never create it up front.
     */
    private ItemRepository repository;

    @NonNull LiveData<Status> status() { return status; }

    @NonNull String categoryKey() { return categoryKey; }
    void setCategoryKey(@NonNull String key) { categoryKey = key; }

    @NonNull String eventDate() { return eventDate; }
    void setEventDate(@NonNull String date) { eventDate = date; }

    /** Call only when Firebase is configured and someone is signed in (LostFragment checks both). */
    void post(@NonNull ItemDraft draft) {
        if (status.getValue() == Status.WORKING) return;
        status.setValue(Status.WORKING);
        try {
            if (repository == null) repository = new ItemRepository();
            repository.create(draft).addOnCompleteListener(task ->
                    status.setValue(task.isSuccessful() ? Status.SUCCESS : Status.ERROR));
        } catch (RuntimeException error) {
            // Signed out meanwhile, or the draft failed the shared ItemDraft checks.
            status.setValue(Status.ERROR);
        }
    }

    /** The screen showed the success message: clear the form choices and go back to idle. */
    void finishSuccess() {
        categoryKey = "";
        eventDate = "";
        status.setValue(Status.IDLE);
    }
}
