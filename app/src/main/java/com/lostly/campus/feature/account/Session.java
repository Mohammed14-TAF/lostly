package com.lostly.campus.feature.account;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.data.FirebaseProvider;

/**
 * Who is signed in, for every screen in the app.
 *
 * Lost and Found screens: check {@link #isSignedIn(Context)} before showing a "post report" form,
 * and send signed-out users to the Account tab with {@code Tabs.open(this, R.id.nav_account)}.
 * The Firestore rules also reject writes from signed-out users, so this is about a friendly screen,
 * not the only protection.
 */
public final class Session {
    private static UserLiveData user;

    private Session() { }

    /** True when Firebase is set up and someone is signed in. */
    public static boolean isSignedIn(@NonNull Context context) {
        return currentUser(context) != null;
    }

    /** The signed-in user, or null when signed out or when Firebase is not configured. */
    @Nullable
    public static FirebaseUser currentUser(@NonNull Context context) {
        if (!FirebaseProvider.isConfigured(context)) return null;
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    /** Emits the signed-in user (or null) now and whenever it changes. Observe with getViewLifecycleOwner(). */
    @NonNull
    public static LiveData<FirebaseUser> user(@NonNull Context context) {
        if (user == null) user = new UserLiveData(FirebaseProvider.isConfigured(context.getApplicationContext()));
        return user;
    }

    private static final class UserLiveData extends LiveData<FirebaseUser> {
        private final boolean configured;
        private final FirebaseAuth.AuthStateListener listener = auth -> setValue(auth.getCurrentUser());

        UserLiveData(boolean configured) {
            super(null);
            this.configured = configured;
        }

        @Override
        protected void onActive() {
            if (configured) FirebaseAuth.getInstance().addAuthStateListener(listener);
        }

        @Override
        protected void onInactive() {
            if (configured) FirebaseAuth.getInstance().removeAuthStateListener(listener);
        }
    }
}
