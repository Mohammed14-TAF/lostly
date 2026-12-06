package com.lostly.campus.feature.home;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentHomeBinding;
import com.lostly.campus.feature.account.Session;

/** The first screen: shows whether you are signed in and links to the other tabs. */
public class HomeFragment extends Fragment {
    public HomeFragment() { super(R.layout.fragment_home); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentHomeBinding binding = FragmentHomeBinding.bind(view);
        binding.openLost.setOnClickListener(v -> Tabs.open(this, R.id.nav_lost));
        binding.openFound.setOnClickListener(v -> Tabs.open(this, R.id.nav_found));
        binding.openAccount.setOnClickListener(v -> Tabs.open(this, R.id.nav_account));

        if (!FirebaseProvider.isConfigured(requireContext())) {
            binding.accountStatus.setText(R.string.firebase_missing);
            binding.openAccount.setVisibility(View.GONE);
            return;
        }
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                binding.accountStatus.setText(getString(R.string.home_signed_in, user.getEmail()));
                binding.openAccount.setText(R.string.home_open_profile);
            } else {
                binding.accountStatus.setText(R.string.home_signed_out);
                binding.openAccount.setText(R.string.home_sign_in);
            }
        });
    }
}
