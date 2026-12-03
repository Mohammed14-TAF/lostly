package com.lostly.campus.data;

import com.google.android.gms.tasks.Task;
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
