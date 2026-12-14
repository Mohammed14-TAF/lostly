package com.lostly.campus.feature.lost;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.lostly.campus.data.ItemRepository;
import java.util.ArrayList;
import java.util.List;

/**
 * The lost reports among the 50 newest reports, kept up to date by a Firestore listener.
 * The listener runs only while the list is on screen: it is added in onActive() and removed
 * in onInactive(), as TEAM_PLAN.md asks. Use only when Firebase is configured and someone is
 * signed in (LostFragment checks both before showing the list).
 */
final class LostReportsLiveData extends LiveData<LostListState> {
    @Nullable private ListenerRegistration registration;

    LostReportsLiveData() {
        super(LostListState.loading());
    }

    @Override
    protected void onActive() {
        listen();
    }

    @Override
    protected void onInactive() {
        stop();
    }

    /** Starts again after an error. */
    void retry() {
        stop();
        setValue(LostListState.loading());
        if (hasActiveObservers()) listen();
    }

    private void listen() {
        if (registration != null) return;
        LostListState current = getValue();
        // Keep showing the last reports while the listener reconnects; after an error, show loading again.
        if (current == null || current.kind == LostListState.Kind.ERROR) setValue(LostListState.loading());
        try {
            // INCLUDE: also tells us when the server answers, so "from cache, nothing yet" can become "empty".
            registration = new ItemRepository().latest().addSnapshotListener(MetadataChanges.INCLUDE, (snapshot, error) -> {
                if (error != null || snapshot == null) {
                    stop(); // Firestore ends a listener after an error; forget it so a retry starts a new one.
                    setValue(LostListState.error());
                    return;
                }
                List<LostReport> reports = new ArrayList<>();
                for (QueryDocumentSnapshot document : snapshot) {
                    reports.add(LostReport.from(document.getId(), document.getData()));
                }
                setValue(LostListState.of(reports, snapshot.getMetadata().isFromCache()));
            });
        } catch (RuntimeException error) {
            setValue(LostListState.error());
        }
    }

    private void stop() {
        if (registration == null) return;
        registration.remove();
        registration = null;
    }
}
