package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentLostBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.Tabs;

/**
 * The Lost tab (Member 2). Shows a message when Firebase is missing or nobody is signed in;
 * otherwise hosts the Lost screens inside it (for now, the lost-report form).
 */
public class LostFragment extends Fragment {
    public LostFragment() { super(R.layout.fragment_lost); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentLostBinding binding = FragmentLostBinding.bind(view);

        if (!FirebaseProvider.isConfigured(requireContext())) {
            showMessage(binding, getString(R.string.firebase_missing), false);
            return;
        }
        if (!Session.isSignedIn(requireContext())) {
            showMessage(binding, getString(R.string.lost_signed_out), true);
            return;
        }

        binding.lostMessageGroup.setVisibility(View.GONE);
        binding.lostContent.setVisibility(View.VISIBLE);
        if (getChildFragmentManager().findFragmentById(R.id.lost_content) == null) {
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.lost_content, new LostFormFragment())
                    .commit();
        }
    }

    private void showMessage(FragmentLostBinding binding, String message, boolean offerSignIn) {
        binding.lostContent.setVisibility(View.GONE);
        binding.lostMessageGroup.setVisibility(View.VISIBLE);
        binding.lostMessage.setText(message);
        binding.lostMessageAction.setVisibility(offerSignIn ? View.VISIBLE : View.GONE);
        if (offerSignIn) {
            binding.lostMessageAction.setText(R.string.lost_sign_in);
            binding.lostMessageAction.setOnClickListener(v -> Tabs.open(this, R.id.nav_account));
        }
    }
}
