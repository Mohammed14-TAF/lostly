package com.lostly.campus.feature.claims;

import android.content.Context;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.util.Consumer;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.lostly.campus.R;
import com.lostly.campus.data.ClaimRepository;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.databinding.ItemClaimBinding;
import com.lostly.campus.databinding.ViewClaimsBinding;
import com.lostly.campus.ui.StateMessage;
import java.util.ArrayList;
import java.util.List;

/**
 * The ownership question part of a found item's details. A claimant answers under "This is mine" and sees their
 * claim's status; the finder sees each answer next to the correct one and accepts or rejects it by hand.
 * It owns its Firestore listeners: call {@link #start} once and {@link #stop} from onDestroyView.
 */
public final class ClaimsSection {
    private final ViewClaimsBinding views;
    private final String uid;
    private final Runnable shareEmail;
    private final Runnable onReturned;
    private final ClaimRepository repository;
    private final List<ListenerRegistration> listeners = new ArrayList<>();
    @Nullable private AlertDialog dialog;
    private boolean stopped;

    /** The claimant pressed "This is mine", so the answer box is open. */
    private boolean claiming;
    @Nullable private DocumentSnapshot item;
    /** My own claim; null until the first answer from Firestore. */
    @Nullable private DocumentSnapshot mine;
    @Nullable private List<DocumentSnapshot> all;
    /** Null until it has loaded; there is nothing to compare with before that. */
    @Nullable private String correctAnswer;
    private boolean listeningForClaims;

    public ClaimsSection(@NonNull ViewClaimsBinding views, @NonNull String itemId, @NonNull String uid,
                         boolean claiming, @NonNull Runnable shareEmail, @NonNull Runnable onReturned) {
        this.views = views;
        this.uid = uid;
        this.claiming = claiming;
        this.shareEmail = shareEmail;
        this.onReturned = onReturned;
        repository = new ClaimRepository(itemId);
    }

    public boolean isClaiming() { return claiming; }

    public void start() {
        views.claimStart.setOnClickListener(v -> {
            claiming = true;
            render();
            views.claimAnswerInput.requestFocus();
        });
        views.claimSend.setOnClickListener(v -> send());
        views.claimWithdraw.setOnClickListener(v -> write(repository.withdraw(uid), () -> {
            claiming = false;
            render();
        }));
        listeners.add(repository.item().addSnapshotListener(onLoaded(snapshot -> {
            boolean wasOpen = isOpen();
            item = snapshot;
            // From the live item, so it survives rotation; the sheet's arguments still say "open".
            if ("returned".equals(item.getString("status"))) onReturned.run();
            boolean first = !listeningForClaims;
            listenForClaims();
            // The claim list only depends on the item through "open": no need to rebuild it for other changes.
            if (first || wasOpen != isOpen()) render();
        })));
    }

    /** Ignores results after {@link #stop}, and shows a message when a read fails. */
    private <T> EventListener<T> onLoaded(Consumer<T> use) {
        return (snapshot, error) -> {
            if (stopped) return;
            if (snapshot == null || error != null) showError(R.string.claim_load_failed);
            else use.accept(snapshot);
        };
    }

    public void stop() {
        stopped = true;
        for (ListenerRegistration listener : listeners) listener.remove();
        listeners.clear();
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }

    private boolean isOwner() {
        return item != null && uid.equals(item.getString("ownerId"));
    }

    /** Once, and only for an item with a question: the finder gets every claim, anyone else just their own. */
    private void listenForClaims() {
        if (listeningForClaims || item == null || item.getString("ownershipQuestion") == null) return;
        listeningForClaims = true;
        if (isOwner()) {
            listeners.add(repository.answer().addSnapshotListener(this.<DocumentSnapshot>onLoaded(snapshot -> {
                correctAnswer = snapshot.getString("answer");
                render();
            })));
            listeners.add(repository.allClaims().addSnapshotListener(this.<QuerySnapshot>onLoaded(snapshot -> {
                all = snapshot.getDocuments();
                render();
            })));
        } else {
            listeners.add(repository.claim(uid).addSnapshotListener(this.<DocumentSnapshot>onLoaded(snapshot -> {
                mine = snapshot;
                render();
            })));
        }
    }

    private boolean isOpen() {
        return item != null && "open".equals(item.getString("status"));
    }

    private void render() {
        String question = item == null ? null : item.getString("ownershipQuestion");
        boolean open = isOpen();
        boolean owner = isOwner();
        boolean claimed = mine != null && mine.exists();
        // Nothing to show without a question, or to a non-claimant once the item has been given back.
        boolean visible = question != null && (owner || claimed || (open && mine != null));
        show(views.getRoot(), visible);
        if (!visible) return;
        views.claimQuestion.setText(question);
        show(views.claimOwner, owner);
        // "mine" is only ever set for someone who is not the owner.
        show(views.claimStatus, claimed);
        show(views.claimStart, !owner && !claimed && !claiming);
        show(views.claimForm, !owner && !claimed && claiming);
        String status = claimed ? mine.getString("status") : null;
        show(views.claimWithdraw, ClaimRepository.PENDING.equals(status));
        if (claimed) {
            boolean closed = !open && ClaimRepository.PENDING.equals(status);
            views.claimStatus.setText(closed ? R.string.claim_status_closed : statusText(status));
        }
        if (owner) renderClaims(open);
    }

    private void renderClaims(boolean open) {
        views.claimList.removeAllViews();
        if (all == null) StateMessage.show(views.claimMessage, StateMessage.Kind.LOADING, R.string.claim_loading);
        else if (all.isEmpty()) StateMessage.show(views.claimMessage, StateMessage.Kind.EMPTY, R.string.claim_none);
        else views.claimMessage.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(context());
        for (int i = 0; all != null && i < all.size(); i++) {
            DocumentSnapshot claim = all.get(i);
            String status = claim.getString("status");
            ItemClaimBinding row = ItemClaimBinding.inflate(inflater, views.claimList, false);
            row.claimNumber.setText(context().getString(R.string.claim_number, i + 1));
            row.claimTheirs.setText(claim.getString("answer"));
            row.claimCorrect.setText(correctAnswer);
            row.claimDecision.setText(decisionText(status, open));
            show(row.claimButtons, open && ClaimRepository.PENDING.equals(status));
            row.claimAccept.setEnabled(correctAnswer != null);
            row.claimReject.setEnabled(correctAnswer != null);
            row.claimAccept.setOnClickListener(v -> write(
                    repository.decide(claim.getId(), ClaimRepository.ACCEPTED), this::suggestNextStep));
            row.claimReject.setOnClickListener(v -> write(
                    repository.decide(claim.getId(), ClaimRepository.REJECTED), null));
            views.claimList.addView(row.getRoot());
        }
    }

    private void send() {
        Editable typed = views.claimAnswerInput.getText();
        String answer = typed == null ? "" : typed.toString().trim();
        if (answer.isEmpty()) {
            views.claimAnswerLayout.setError(context().getString(R.string.claim_error_empty));
            return;
        }
        views.claimAnswerLayout.setError(null);
        write(repository.submit(uid, answer), () -> {
            claiming = false;
            views.claimAnswerInput.setText(null);
            render();
        });
    }

    private void suggestNextStep() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context())
                .setTitle(R.string.claim_accepted_title)
                .setMessage(R.string.claim_accepted_message)
                .setPositiveButton(R.string.claim_share_email, (d, which) -> shareEmail.run())
                .setNegativeButton(R.string.claim_later, null)
                .setNeutralButton(R.string.claim_mark_returned, (d, which) -> confirmReturned());
        dialog = builder.show();
    }

    private void confirmReturned() {
        if (item == null) return;
        dialog = new MaterialAlertDialogBuilder(context())
                .setTitle(R.string.lost_mark_title)
                .setMessage(context().getString(R.string.lost_mark_message, item.getString("title")))
                .setPositiveButton(R.string.claim_mark_returned, (d, which) -> markReturned())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void markReturned() {
        write(new ItemRepository().markReturned(repository.item().getId()), null);
    }

    /** Runs a write; the listeners show the result. A rejected write gets a message. */
    private void write(Task<?> task, @Nullable Runnable onSuccess) {
        views.claimError.setVisibility(View.GONE);
        task.addOnCompleteListener(result -> {
            if (stopped) return;
            if (!result.isSuccessful()) showError(R.string.claim_failed);
            else if (onSuccess != null) onSuccess.run();
        });
    }

    private void showError(@StringRes int message) {
        show(views.getRoot(), true);
        views.claimError.setText(message);
        show(views.claimError, true);
    }

    private Context context() { return views.getRoot().getContext(); }

    private static void show(View view, boolean visible) {
        view.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** The same status as the finder sees it. */
    @StringRes
    private static int decisionText(@Nullable String status, boolean open) {
        if (ClaimRepository.ACCEPTED.equals(status)) return R.string.claim_decision_accepted;
        if (ClaimRepository.REJECTED.equals(status)) return R.string.claim_decision_rejected;
        return open ? R.string.claim_decision_pending : R.string.claim_status_closed;
    }

    @StringRes
    private static int statusText(@Nullable String status) {
        if (ClaimRepository.ACCEPTED.equals(status)) return R.string.claim_status_accepted;
        if (ClaimRepository.REJECTED.equals(status)) return R.string.claim_status_rejected;
        return R.string.claim_status_pending;
    }
}
