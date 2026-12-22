package com.lostly.campus.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import com.lostly.campus.data.ItemRepository;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Copies Firestore reports into the local "reports" table while the app is open and someone is signed in.
 * MainActivity starts and stops it; screens never call it.
 *
 * Two listeners: the 50 newest reports (what Home and the lists show) and the signed-in student's own
 * reports (needed for possible matches). A report that leaves a query is deleted locally only after
 * Firestore confirms it no longer exists: leaving "the 50 newest" is not the same as being deleted,
 * and deleting the row would also delete it from saved reports.
 */
public final class ReportSync {
    private static final int MINE_LIMIT = 50;
    /** Most reports checked per start for deletions that happened while the app was closed. */
    private static final int CHECK_LIMIT = 20;

    private static ReportSync instance;

    private final LostlyDatabase database;
    private ListenerRegistration latest;
    private ListenerRegistration mine;
    private String uid;
    private boolean checkedMissing;

    private ReportSync(@NonNull Context context) {
        database = LostlyDatabase.get(context);
    }

    @NonNull
    public static synchronized ReportSync get(@NonNull Context context) {
        if (instance == null) instance = new ReportSync(context.getApplicationContext());
        return instance;
    }

    /** Starts copying for this student; null stops. Calling it again for the same student does nothing. */
    public void start(@Nullable String uid) {
        if (uid == null) {
            stop();
            return;
        }
        if (uid.equals(this.uid) && latest != null) return;
        stop();
        this.uid = uid;
        checkedMissing = false;
        latest = new ItemRepository().latest().addSnapshotListener((snapshot, error) -> apply(snapshot, error, true));
        mine = FirebaseFirestore.getInstance().collection("items").whereEqualTo("ownerId", uid).limit(MINE_LIMIT)
                .addSnapshotListener((snapshot, error) -> apply(snapshot, error, false));
    }

    public void stop() {
        if (latest != null) latest.remove();
        if (mine != null) mine.remove();
        latest = null;
        mine = null;
        uid = null;
    }

    /**
     * For the background check while the app is closed: downloads the reports posted after the newest local one
     * (at most 50), so a check with nothing new costs about one read. Blocks, so call it off the main thread.
     */
    public static void fetchNew(@NonNull LostlyDatabase database) throws Exception {
        Long newest = database.reports().newestCreatedAt();
        Query query = new ItemRepository().latest();
        if (newest != null) query = query.whereGreaterThan("createdAt", new Timestamp(new Date(newest)));
        QuerySnapshot snapshot = Tasks.await(query.get(Source.SERVER), 30, TimeUnit.SECONDS);
        List<ReportEntity> rows = new ArrayList<>();
        for (DocumentSnapshot document : snapshot.getDocuments()) {
            ReportEntity row = toRow(document);
            if (row != null) rows.add(row);
        }
        if (!rows.isEmpty()) database.reports().upsertAll(rows);
    }

    /** On sign-out: forget the local reports, saved reports and search history of the student who left. */
    public void clearLocalData() {
        stop();
        LostlyDatabase.WRITE_EXECUTOR.execute(() -> database.userData().clearAll());
    }

    private void apply(@Nullable QuerySnapshot snapshot, @Nullable FirebaseFirestoreException error, boolean newest) {
        // On an error keep what is stored: the local lists still work offline.
        if (error != null || snapshot == null || uid == null) return;
        List<ReportEntity> changed = new ArrayList<>();
        for (DocumentChange change : snapshot.getDocumentChanges()) {
            DocumentSnapshot document = change.getDocument();
            if (change.getType() == DocumentChange.Type.REMOVED) {
                deleteIfGone(document.getId());
            } else {
                ReportEntity row = toRow(document);
                if (row != null) changed.add(row);
            }
        }
        if (!changed.isEmpty()) LostlyDatabase.WRITE_EXECUTOR.execute(() -> database.reports().upsertAll(changed));
        if (newest && !checkedMissing && !snapshot.getMetadata().isFromCache()) {
            checkedMissing = true;
            checkMissing(snapshot, uid);
        }
    }

    /** Reports stored before this start but not in the newest 50: check whether they were deleted meanwhile. */
    private void checkMissing(@NonNull QuerySnapshot snapshot, @NonNull String owner) {
        List<String> known = new ArrayList<>();
        for (DocumentSnapshot document : snapshot.getDocuments()) known.add(document.getId());
        if (known.isEmpty()) return;
        LostlyDatabase.WRITE_EXECUTOR.execute(() -> {
            for (String id : database.reports().unconfirmedIds(owner, known, CHECK_LIMIT)) deleteIfGone(id);
        });
    }

    private void deleteIfGone(@NonNull String id) {
        FirebaseFirestore.getInstance().collection("items").document(id).get(Source.SERVER)
                .addOnSuccessListener(document -> {
                    if (!document.exists()) LostlyDatabase.WRITE_EXECUTOR.execute(() -> database.reports().deleteById(id));
                });
        // Offline or no permission: keep the row; the next start checks again.
    }

    @Nullable
    private static ReportEntity toRow(@NonNull DocumentSnapshot document) {
        Timestamp created = document.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.NONE);
        return ReportMapper.from(document.getId(), document.getData(),
                created == null ? null : created.toDate().getTime());
    }
}
