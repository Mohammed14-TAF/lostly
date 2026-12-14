package com.lostly.campus.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.Map;

/** Shared by members 2 and 3. Call only after Firebase configuration and sign-in. */
public final class ItemRepository {
    private final FirebaseFirestore database = FirebaseFirestore.getInstance();
    public Task<DocumentReference> create(ItemDraft draft) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) throw new IllegalStateException("Sign in before posting.");
        Map<String, Object> fields = draft.fields();
        fields.put("ownerId", user.getUid());
        fields.put("status", "open");
        fields.put("createdAt", FieldValue.serverTimestamp());
        return database.collection("items").add(fields);
    }
    /** Creates a report; with shareEmail true it also stores the verified account email as contactEmail. */
    public Task<DocumentReference> create(ItemDraft draft, boolean shareEmail) {
        if (!shareEmail) return create(draft);
        Map<String, Object> fields = draft.fields();
        return verifiedEmail().onSuccessTask(email -> {
            fields.put("ownerId", FirebaseAuth.getInstance().getCurrentUser().getUid());
            fields.put("status", "open");
            fields.put("createdAt", FieldValue.serverTimestamp());
            fields.put("contactEmail", email);
            return database.collection("items").add(fields);
        });
    }
    /** Turns email sharing on (verified account email) or off (removes contactEmail) for one report. */
    public Task<Void> setEmailShared(String id, boolean share) {
        if (!share) return database.collection("items").document(id).update("contactEmail", FieldValue.delete());
        return verifiedEmail().onSuccessTask(email ->
                database.collection("items").document(id).update("contactEmail", email));
    }
    /** Reloads the user and refreshes the ID token so the rules see the current email_verified; fails unless the email is verified. */
    private Task<String> verifiedEmail() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) throw new IllegalStateException("Sign in before sharing your email.");
        return user.reload().onSuccessTask(unused -> user.getIdToken(true)).onSuccessTask(token -> {
            String email = user.getEmail();
            if (email == null || email.isEmpty()) {
                return Tasks.forException(new IllegalStateException("Your account has no email address to share."));
            }
            if (!user.isEmailVerified()) {
                return Tasks.forException(new IllegalStateException("Verify your email before sharing it."));
            }
            return Tasks.forResult(email);
        });
    }
    public Query latest() {
        return database.collection("items").orderBy("createdAt", Query.Direction.DESCENDING).limit(50);
    }
    public Task<Void> update(String id, ItemDraft draft) {
        return database.collection("items").document(id).update(draft.fields());
    }
    public Task<Void> markReturned(String id) {
        return database.collection("items").document(id).update("status", "returned");
    }
    public Task<Void> delete(String id) {
        return database.collection("items").document(id).delete();
    }
}
