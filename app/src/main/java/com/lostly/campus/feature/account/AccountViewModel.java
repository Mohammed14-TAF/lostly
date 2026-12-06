package com.lostly.campus.feature.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Runs sign-in, registration, email verification, password reset and sign-out. It survives
 * screen rotation, so a request that is already running is never sent twice.
 */
public class AccountViewModel extends ViewModel {
    public enum Status { IDLE, WORKING, ERROR, RESET_SENT, VERIFICATION_SENT }

    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    private AuthError lastError = AuthError.UNKNOWN;

    public LiveData<Status> status() { return status; }

    /** The reason for the most recent failure; meaningful while status is ERROR. */
    public AuthError lastError() { return lastError; }

    public boolean isWorking() { return status.getValue() == Status.WORKING; }

    public void authenticate(String email, String password, boolean register) {
        if (isWorking()) return;
        status.setValue(Status.WORKING);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        Task<AuthResult> task = register
                ? auth.createUserWithEmailAndPassword(email, password)
                : auth.signInWithEmailAndPassword(email, password);
        task.addOnCompleteListener(result -> {
            if (!result.isSuccessful()) {
                fail(classify(result.getException()));
                return;
            }
            FirebaseUser user = result.getResult() == null ? null : result.getResult().getUser();
            if (register && user != null) {
                // New accounts get a verification link so we know the email really belongs to them.
                user.sendEmailVerification().addOnCompleteListener(sent ->
                        status.setValue(sent.isSuccessful() ? Status.VERIFICATION_SENT : Status.IDLE));
            } else {
                status.setValue(Status.IDLE);
            }
        });
    }

    public void resendVerification() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || isWorking()) return;
        status.setValue(Status.WORKING);
        user.sendEmailVerification().addOnCompleteListener(result -> {
            if (result.isSuccessful()) status.setValue(Status.VERIFICATION_SENT);
            else fail(classify(result.getException()));
        });
    }

    /** Asks Firebase again whether the email is verified, after the user opened the link. */
    public void refreshVerification() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || isWorking()) return;
        status.setValue(Status.WORKING);
        user.reload().addOnCompleteListener(result -> {
            if (result.isSuccessful()) status.setValue(Status.IDLE);
            else fail(classify(result.getException()));
        });
    }

    public void sendPasswordReset(String email) {
        if (isWorking()) return;
        status.setValue(Status.WORKING);
        FirebaseAuth.getInstance().sendPasswordResetEmail(email).addOnCompleteListener(result -> {
            AuthError error = result.isSuccessful() ? null : classify(result.getException());
            // Show the same message whether or not the account exists, so this screen
            // never reveals which emails are registered.
            if (error == AuthError.NETWORK || error == AuthError.TOO_MANY_REQUESTS) fail(error);
            else status.setValue(Status.RESET_SENT);
        });
    }

    public void signOut() {
        FirebaseAuth.getInstance().signOut();
        status.setValue(Status.IDLE);
    }

    private void fail(AuthError error) {
        lastError = error;
        status.setValue(Status.ERROR);
    }

    static AuthError classify(Exception error) {
        if (error instanceof FirebaseNetworkException) return AuthError.NETWORK;
        if (error instanceof FirebaseTooManyRequestsException) return AuthError.TOO_MANY_REQUESTS;
        if (error instanceof FirebaseAuthException) {
            return AuthError.fromFirebaseCode(((FirebaseAuthException) error).getErrorCode());
        }
        return AuthError.UNKNOWN;
    }
}
