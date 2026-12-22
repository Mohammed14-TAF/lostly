package com.lostly.campus.feature.found;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.data.ItemRepository;
import java.util.function.Supplier;

/**
 * The details sheet's contact email and WhatsApp number, and the "Share / Stop sharing" requests.
 * Survives rotation, so a running request is not lost or sent twice.
 */
public class FoundContactViewModel extends ViewModel {
    enum Status { IDLE, SAVING, FAILED }

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private boolean started;
    @Nullable private String contactEmail;
    @Nullable private String whatsapp;
    @Nullable private String failureMessage;

    /** Sets the email and number shown at first. Ignored after rotation, when this model already has the latest ones. */
    void start(@Nullable String email, @Nullable String number) {
        if (started) return;
        started = true;
        contactEmail = email;
        whatsapp = number;
    }

    LiveData<Status> status() { return status; }

    boolean isSaving() { return status.getValue() == Status.SAVING; }

    @Nullable
    String contactEmail() { return contactEmail; }

    @Nullable
    String whatsapp() { return whatsapp; }

    /** Why the last change failed, when the repository said so; null means "show the general error". */
    @Nullable
    String failureMessage() { return failureMessage; }

    /** Shares the verified account email on the report, or removes it. Does nothing while a change is running. */
    void setShared(String reportId, boolean share) {
        run(() -> new ItemRepository().setEmailShared(reportId, share),
                () -> contactEmail = share ? accountEmail() : null);
    }

    /** Removes the WhatsApp number from the report. Does nothing while a change is running. */
    void stopWhatsapp(String reportId) {
        run(() -> new ItemRepository().setWhatsapp(reportId, null), () -> whatsapp = null);
    }

    /** Runs one change; on success applies it here, then the sheet redraws from {@link #status}. */
    private void run(Supplier<Task<Void>> change, Runnable onSuccess) {
        if (isSaving()) return;
        failureMessage = null;
        status.setValue(Status.SAVING);
        try {
            change.get().addOnCompleteListener(result -> {
                if (result.isSuccessful()) {
                    onSuccess.run();
                    status.setValue(Status.IDLE);
                } else {
                    fail(result.getException());
                }
            });
        } catch (RuntimeException signedOutOrUnexpected) {
            fail(signedOutOrUnexpected);
        }
    }

    /** The repository stored this verified email as contactEmail. */
    @Nullable
    private static String accountEmail() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null : user.getEmail();
    }

    private void fail(@Nullable Exception error) {
        failureMessage = error instanceof IllegalStateException ? error.getMessage() : null;
        status.setValue(Status.FAILED);
    }
}
