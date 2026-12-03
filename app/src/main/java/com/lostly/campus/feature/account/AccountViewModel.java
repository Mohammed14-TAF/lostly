package com.lostly.campus.feature.account;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AccountViewModel extends ViewModel {
    public enum Status { IDLE, WORKING, SUCCESS, ERROR }
    private final MutableLiveData<Status> status = new MutableLiveData<>(Status.IDLE);
    public LiveData<Status> status() { return status; }
    public FirebaseUser currentUser() { return FirebaseAuth.getInstance().getCurrentUser(); }
    public void authenticate(String email, String password, boolean register) {
        if (status.getValue() == Status.WORKING) return;
        status.setValue(Status.WORKING);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        Task<AuthResult> task = register ? auth.createUserWithEmailAndPassword(email, password)
                : auth.signInWithEmailAndPassword(email, password);
        task.addOnCompleteListener(result -> status.setValue(result.isSuccessful() ? Status.SUCCESS : Status.ERROR));
    }
    public void signOut() {
        FirebaseAuth.getInstance().signOut();
        status.setValue(Status.IDLE);
    }
}
