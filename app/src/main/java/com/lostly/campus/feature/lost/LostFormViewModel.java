package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.data.ReportOptions;
import java.util.function.Supplier;

/**
 * Posts or updates a lost report and remembers the form choices (category, place, date). They are kept in
 * SavedStateHandle, so they also come back when Android closes the app in the background, like the typed text.
 */
public class LostFormViewModel extends ViewModel {
    public enum Status { IDLE, WORKING, SUCCESS, ERROR }

    private static final String CATEGORY = "chosen_category";
    private static final String DATE = "chosen_date";
    private static final String PLACE = "chosen_place";
    private static final String SHARE_EMAIL = "share_email";

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private final SavedStateHandle choices;

    /**
     * Created only when saving. ItemRepository connects to Firestore as soon as it is built,
     * which crashes when Firebase is not configured, so never create it up front.
     */
    private ItemRepository repository;

    public LostFormViewModel(@NonNull SavedStateHandle choices) {
        this.choices = choices;
    }

    @NonNull LiveData<Status> status() { return status; }

    @NonNull String categoryKey() { return choice(CATEGORY); }
    void setCategoryKey(@NonNull String key) { choices.set(CATEGORY, key); }

    /** The place dropdown's choice: a CampusPlaces key, CampusPlaces.OTHER or "". */
    @NonNull String placeChoice() { return choice(PLACE); }
    void setPlaceChoice(@NonNull String place) { choices.set(PLACE, place); }

    @NonNull String eventDate() { return choice(DATE); }
    void setEventDate(@NonNull String date) { choices.set(DATE, date); }

    /** The "Show my email" box. */
    boolean shareEmail() { return Boolean.TRUE.equals(choices.get(SHARE_EMAIL)); }
    void setShareEmail(boolean share) { choices.set(SHARE_EMAIL, share); }

    /** Call only when Firebase is configured and someone is signed in (LostFragment checks both). */
    void post(@NonNull ItemDraft draft, @NonNull ReportOptions options) {
        save(() -> repository.create(draft, options));
    }

    /**
     * Saves changes to a report the signed-in user owns; the Firestore rules reject anyone else.
     * See ItemRepository.update for {@code shareEmail} (null = unchanged) and {@code whatsapp} (null = none).
     */
    void update(@NonNull String reportId, @NonNull ItemDraft draft, @Nullable Boolean shareEmail,
                @Nullable String whatsapp) {
        save(() -> repository.update(reportId, draft, shareEmail, whatsapp));
    }

    private void save(Supplier<Task<?>> write) {
        if (status.getValue() == Status.WORKING) return;
        status.setValue(Status.WORKING);
        try {
            if (repository == null) repository = new ItemRepository();
            write.get().addOnCompleteListener(task ->
                    status.setValue(task.isSuccessful() ? Status.SUCCESS : Status.ERROR));
        } catch (RuntimeException error) {
            // Signed out meanwhile, or the draft failed the shared ItemDraft checks.
            status.setValue(Status.ERROR);
        }
    }

    /** After a successful save: clear the form choices and go back to idle. */
    void finishSuccess() {
        setCategoryKey("");
        setPlaceChoice("");
        setEventDate("");
        setShareEmail(false);
        status.setValue(Status.IDLE);
    }

    @NonNull
    private String choice(String key) {
        String value = choices.get(key);
        return value == null ? "" : value;
    }
}
