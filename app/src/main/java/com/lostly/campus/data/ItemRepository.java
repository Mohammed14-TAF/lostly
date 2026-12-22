package com.lostly.campus.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import java.util.Collections;
import java.util.Map;

/** Shared by members 2 and 3. Call only after Firebase configuration and sign-in. */
public final class ItemRepository {
    private final FirebaseFirestore database = FirebaseFirestore.getInstance();
    public Task<DocumentReference> create(ItemDraft draft) {
        return create(draft, ReportOptions.email(false));
    }
    /** Creates a report; with shareEmail true it also stores the verified account email as contactEmail. */
    public Task<DocumentReference> create(ItemDraft draft, boolean shareEmail) {
        return create(draft, ReportOptions.email(shareEmail));
    }
    /** Creates a found report with a secret question (see {@link #create(ItemDraft, ReportOptions)}). */
    public Task<?> create(ItemDraft draft, boolean shareEmail, String question, String answer) {
        return create(draft, new ReportOptions(shareEmail, null, question, answer, null, null, null));
    }
    /**
     * Creates a report with its options: the verified account email as contactEmail when shared, the WhatsApp
     * number as contactWhatsapp when set (lost or found), the handover
     * fields of a found report, and a secret question. The question goes on the report, the correct answer in
     * private/answer (owner only), both in one batch. Throws at once when signed out or a field is invalid.
     */
    public Task<DocumentReference> create(ItemDraft draft, ReportOptions options) {
        Map<String, Object> fields = newReport(draft);
        fields.putAll(options.handoverFields(draft.type));
        if (options.hasWhatsapp()) fields.put("contactWhatsapp", options.whatsapp);
        Task<String> email = options.shareEmail ? verifiedEmail() : Tasks.forResult(null);
        return email.onSuccessTask(shared -> {
            if (shared != null) fields.put("contactEmail", shared);
            if (options.hasQuestion()) fields.put("ownershipQuestion", options.question);
            DocumentReference item = database.collection("items").document();
            WriteBatch batch = database.batch().set(item, fields);
            if (options.hasQuestion()) {
                batch.set(item.collection("private").document("answer"),
                        Collections.singletonMap("answer", options.answer));
            }
            return batch.commit().onSuccessTask(unused -> Tasks.forResult(item));
        });
    }
    /** The fields every new report starts with, owned by the signed-in user. */
    private static Map<String, Object> newReport(ItemDraft draft) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) throw new IllegalStateException("Sign in before posting.");
        Map<String, Object> fields = draft.fields();
        fields.put("ownerId", user.getUid());
        fields.put("status", "open");
        fields.put("createdAt", FieldValue.serverTimestamp());
        return fields;
    }
    /** Turns email sharing on (verified account email) or off (removes contactEmail) for one report. */
    public Task<Void> setEmailShared(String id, boolean share) {
        if (!share) return database.collection("items").document(id).update("contactEmail", FieldValue.delete());
        return verifiedEmail().onSuccessTask(email ->
                database.collection("items").document(id).update("contactEmail", email));
    }
    /** Shares a WhatsApp number (normalized by PhoneNumbers) on one report; null removes contactWhatsapp. */
    public Task<Void> setWhatsapp(String id, String number) {
        return database.collection("items").document(id)
                .update("contactWhatsapp", number == null ? FieldValue.delete() : number);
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
    /**
     * Saves changes to a lost report with its contact details. {@code shareEmail}: true shares the verified account
     * email, false removes it, null leaves it as it is. A null {@code whatsapp} removes the number.
     */
    public Task<Void> update(String id, ItemDraft draft, Boolean shareEmail, String whatsapp) {
        Map<String, Object> fields = draft.fields();
        fields.put("contactWhatsapp", whatsapp == null ? FieldValue.delete() : whatsapp);
        if (Boolean.FALSE.equals(shareEmail)) fields.put("contactEmail", FieldValue.delete());
        Task<String> email = Boolean.TRUE.equals(shareEmail) ? verifiedEmail() : Tasks.forResult(null);
        return email.onSuccessTask(shared -> {
            if (shared != null) fields.put("contactEmail", shared);
            return database.collection("items").document(id).update(fields);
        });
    }
    /** Marks a report returned and, in the same write, removes its contact details (the rules require both). */
    public Task<Void> markReturned(String id) {
        return database.collection("items").document(id).update("status", "returned",
                "contactEmail", FieldValue.delete(), "contactWhatsapp", FieldValue.delete());
    }
    public Task<Void> delete(String id) {
        return database.collection("items").document(id).delete();
    }
}
