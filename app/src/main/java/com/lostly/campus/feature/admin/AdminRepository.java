package com.lostly.campus.feature.admin;

import androidx.annotation.NonNull;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Staff actions. admins/{uid} holds role "admin" or "moderator" (docs/ADMIN.md); both may delete any post.
 * An admin also sees the users directory (users/{uid}) and promotes or demotes moderators. firestore.rules
 * enforces all of this; the first admin is added by hand in the Firebase Console.
 */
public final class AdminRepository {
    /** How many users the admin screen lists, sorted by email. */
    static final int USERS_LIMIT = 200;

    private final FirebaseFirestore database = FirebaseFirestore.getInstance();

    /** Completes with true for an admin or a moderator, and with false otherwise or when the check fails. */
    @NonNull
    public Task<Boolean> isAdmin(@NonNull String uid) {
        return role(uid).continueWith(task -> task.getResult() != Roles.Role.STUDENT);
    }

    /** The user's role; STUDENT when they are not staff or the check fails. */
    @NonNull
    public Task<Roles.Role> role(@NonNull String uid) {
        return database.collection("admins").document(uid).get().continueWith(task -> {
            if (!task.isSuccessful() || task.getResult() == null) return Roles.Role.STUDENT;
            DocumentSnapshot staff = task.getResult();
            return Roles.of(staff.exists(), staff.getString("role"));
        });
    }

    /**
     * Records the signed-in user in the users directory (email and last visit), so an admin can find them.
     * Failures are ignored: the app works the same without it.
     */
    public static void recordVisit(@NonNull FirebaseUser user) {
        if (user.getEmail() == null) return;
        Map<String, Object> entry = new HashMap<>();
        entry.put("email", user.getEmail());
        entry.put("lastSeen", FieldValue.serverTimestamp());
        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).set(entry);
    }

    /** Users with their roles, for an admin. Fails for anyone else (the rules refuse the reads). */
    @NonNull
    public Task<List<Roles.Person>> users() {
        Task<QuerySnapshot> users = database.collection("users").orderBy("email").limit(USERS_LIMIT).get();
        Task<QuerySnapshot> staff = database.collection("admins").get();
        return Tasks.whenAllSuccess(users, staff).continueWith(task -> {
            if (!task.isSuccessful()) throw task.getException();
            Map<String, String> roles = new HashMap<>();
            for (DocumentSnapshot doc : staff.getResult().getDocuments()) roles.put(doc.getId(), doc.getString("role"));
            List<Roles.Person> people = new ArrayList<>();
            for (DocumentSnapshot doc : users.getResult().getDocuments()) {
                String id = doc.getId();
                people.add(new Roles.Person(id, doc.getString("email"), Roles.of(roles.containsKey(id), roles.get(id))));
            }
            return people;
        });
    }

    /** Makes a user a moderator. Only an admin may; firestore.rules checks the fields. */
    @NonNull
    public Task<Void> promote(@NonNull String uid, @NonNull String adminUid) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("role", "moderator");
        entry.put("promotedBy", adminUid);
        entry.put("promotedAt", FieldValue.serverTimestamp());
        return database.collection("admins").document(uid).set(entry);
    }

    /** Takes the moderator role back. Admins cannot be removed from the app. */
    @NonNull
    public Task<Void> demote(@NonNull String uid) {
        return database.collection("admins").document(uid).delete();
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
