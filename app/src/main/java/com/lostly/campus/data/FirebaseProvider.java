package com.lostly.campus.data;

import android.content.Context;
import com.google.firebase.FirebaseApp;

public final class FirebaseProvider {
    private FirebaseProvider() { }
    public static boolean isConfigured(Context context) {
        return !FirebaseApp.getApps(context).isEmpty() || FirebaseApp.initializeApp(context) != null;
    }
}
