package com.lostly.campus;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.data.local.ReportSync;
import com.lostly.campus.databinding.ActivityMainBinding;
import com.lostly.campus.feature.account.AccountFragment;
import com.lostly.campus.feature.account.AppSettings;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.admin.AdminRepository;
import com.lostly.campus.feature.found.FoundFragment;
import com.lostly.campus.feature.home.HomeFragment;
import com.lostly.campus.feature.lost.LostFragment;

public class MainActivity extends AppCompatActivity {
    /** Who the local database was last synced for, to notice a sign-out. */
    private String syncedUid;

    @Override public void onCreate(Bundle state) {
        AppSettings.applyTheme(this); // light / dark, before anything is drawn
        super.onCreate(state);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime()); // Android 15 no longer shrinks the screen for the keyboard
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        binding.navigation.setOnItemSelectedListener(item -> {
            Fragment fragment;
            if (item.getItemId() == R.id.nav_lost) fragment = new LostFragment();
            else if (item.getItemId() == R.id.nav_found) fragment = new FoundFragment();
            else if (item.getItemId() == R.id.nav_account) fragment = new AccountFragment();
            else fragment = new HomeFragment();
            getSupportFragmentManager().beginTransaction().replace(R.id.content, fragment).commit();
            return true;
        });
        if (state == null) binding.navigation.setSelectedItemId(R.id.nav_home);

        // Keep the local database in step with Firestore for whoever is signed in.
        if (FirebaseProvider.isConfigured(this)) {
            Session.user(this).observe(this, changed -> sync());
        }
    }

    @Override protected void onStart() {
        super.onStart();
        if (FirebaseProvider.isConfigured(this)) sync();
    }

    @Override protected void onStop() {
        // Listen to Firestore only while the app is on screen.
        if (FirebaseProvider.isConfigured(this)) ReportSync.get(this).stop();
        super.onStop();
    }

    /**
     * Asks Firebase who is signed in instead of trusting the LiveData value: Session.user() starts as
     * null for a moment even when someone is signed in, and that must not wipe their local data.
     */
    private void sync() {
        FirebaseUser user = Session.currentUser(this);
        ReportSync sync = ReportSync.get(this);
        if (user != null) {
            if (!user.getUid().equals(syncedUid)) AdminRepository.recordVisit(user); // for the admin's users list
            sync.start(user.getUid());
            syncedUid = user.getUid();
        } else {
            if (syncedUid != null) sync.clearLocalData(); // a real sign-out
            else sync.stop();
            syncedUid = null;
        }
    }
}
