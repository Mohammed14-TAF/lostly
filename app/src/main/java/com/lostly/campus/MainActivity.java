package com.lostly.campus;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import com.lostly.campus.databinding.ActivityMainBinding;
import com.lostly.campus.feature.account.AccountFragment;
import com.lostly.campus.feature.found.FoundFragment;
import com.lostly.campus.feature.home.HomeFragment;
import com.lostly.campus.feature.lost.LostFragment;

public class MainActivity extends AppCompatActivity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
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
    }
}
