package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.view.View;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentLostBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.Tabs;

/**
 * The Lost tab (Member 2). Shows a message when Firebase is missing or nobody is signed in;
 * otherwise hosts the Lost screens inside it: the list first, and the form on top of it.
 * MainActivity keeps no back stack, so this fragment handles Back to close the form.
 */
public class LostFragment extends Fragment {
    private final OnBackPressedCallback closeInnerScreen = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            getChildFragmentManager().popBackStack();
        }
    };
    private final FragmentManager.OnBackStackChangedListener innerScreensChanged = this::updateBack;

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
                    .setReorderingAllowed(true)
                    .replace(R.id.lost_content, new LostListFragment())
                    .commit();
        }

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), closeInnerScreen);
        getChildFragmentManager().addOnBackStackChangedListener(innerScreensChanged);
        updateBack(); // after rotation the form may already be open
    }

    @Override
    public void onDestroyView() {
        getChildFragmentManager().removeOnBackStackChangedListener(innerScreensChanged);
        super.onDestroyView();
    }

    /** Back closes the form while it is open; on the list, Back works as usual. */
    private void updateBack() {
        closeInnerScreen.setEnabled(getChildFragmentManager().getBackStackEntryCount() > 0);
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
