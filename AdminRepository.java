package com.lostly.campus.feature.admin;

import androidx.annotation.NonNull;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

/**
 * Moderator actions. A moderator is a user whose UID has a document in admins/{uid}; moderators are added by
 * hand in the Firebase Console (docs/ADMIN.md), never from the app. firestore.rules lets them delete any report.
 */
public final class AdminRepository {
    private final FirebaseFirestore database = FirebaseFirestore.getInstance();

    /** Completes with true when admins/{uid} exists, and with false otherwise or when the check fails. */
    @NonNull
    public Task<Boolean> isAdmin(@NonNull String uid) {
        return database.collection("admins").document(uid).get()
                .continueWith(task -> task.isSuccessful() && task.getResult() != null && task.getResult().exists());
    }

    /**
     * Deletes a report for everyone, with its secret answer and claims, in one batch, so nothing is left
     * behind that a report created later with the same ID could read.
     */
    @NonNull
    public Task<Void> deletePost(@NonNull String itemId) {
        DocumentReference item = database.collection("items").document(itemId);
        return item.collection("claims").get().continueWithTask(claims -> {
            if (!claims.isSuccessful()) throw claims.getException();
            WriteBatch batch = database.batch();
            QuerySnapshot snapshot = claims.getResult();
            for (DocumentSnapshot claim : snapshot.getDocuments()) batch.delete(claim.getReference());
            batch.delete(item.collection("private").document("answer"));
            batch.delete(item);
            return batch.commit();
        });
    }
}
