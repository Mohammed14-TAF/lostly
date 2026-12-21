package com.lostly.campus.data;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.HashMap;
import java.util.Map;

/**
 * The secret ownership answer and the claims of one found item. Only the item's owner can read the answer, so it is
 * never compared in the app: the finder reads each claim and decides. Nothing here is stored in Room.
 * Call only after Firebase configuration and sign-in.
 */
public final class ClaimRepository {
    public static final int QUESTION_MAX = 150;
    public static final int ANSWER_MAX = 100;
    public static final String PENDING = "pending";
    public static final String ACCEPTED = "accepted";
    public static final String REJECTED = "rejected";

    private final DocumentReference item;

    public ClaimRepository(String itemId) {
        item = FirebaseFirestore.getInstance().collection("items").document(itemId);
    }

    public DocumentReference item() { return item; }

    /** The finder's correct answer, in field "answer". */
    public DocumentReference answer() { return item.collection("private").document("answer"); }

    /** The claim of one student; it may not exist. */
    public DocumentReference claim(String uid) { return claims().document(uid); }

    /** For the owner: the claims, oldest first. */
    public Query allClaims() { return claims().orderBy("createdAt").limit(50); }

    public Task<Void> submit(String uid, String answer) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("claimantId", uid);
        fields.put("answer", answer.trim());
        fields.put("status", PENDING);
        fields.put("createdAt", FieldValue.serverTimestamp());
        return claim(uid).set(fields);
    }

    /** Owner only: {@link #ACCEPTED} or {@link #REJECTED}. */
    public Task<Void> decide(String claimantUid, String status) {
        return claim(claimantUid).update("status", status);
    }

    public Task<Void> withdraw(String uid) { return claim(uid).delete(); }

    private CollectionReference claims() { return item.collection("claims"); }
}
