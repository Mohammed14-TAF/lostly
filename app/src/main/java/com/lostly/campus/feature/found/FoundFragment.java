package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentFoundBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.Tabs;
import com.lostly.campus.feature.saved.SavedScreen;
import com.lostly.campus.feature.stats.StatsScreen;

/** The Found tab: checks sign-in and switches between the found list and the found-report form. */
public class FoundFragment extends Fragment {
    private FragmentFoundBinding binding;
    private FoundViewModel viewModel;
    private boolean signedIn;

    public FoundFragment() { super(R.layout.fragment_found); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentFoundBinding.bind(view);
        // Scoped to this fragment, so FoundBrowseFragment and FoundFormFragment share it.
        viewModel = new ViewModelProvider(this).get(FoundViewModel.class);

        binding.signIn.setOnClickListener(v -> Tabs.open(this, R.id.nav_account));
        binding.savedButton.setOnClickListener(v -> SavedScreen.show(this));
        binding.statsButton.setOnClickListener(v -> StatsScreen.show(this));
        binding.modeToggle.addOnButtonCheckedListener((group, buttonId, checked) -> {
            if (checked) viewModel.setBrowsing(buttonId == R.id.mode_browse);
        });
        viewModel.browsing().observe(getViewLifecycleOwner(), browsing -> showMode());

        if (!FirebaseProvider.isConfigured(requireContext())) {
            binding.signedOutMessage.setText(R.string.firebase_missing);
            binding.signIn.setVisibility(View.GONE);
            showSignedIn(false);
            return;
        }
        showSignedIn(Session.isSignedIn(requireContext()));
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> showSignedIn(user != null));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void showSignedIn(boolean signedIn) {
        this.signedIn = signedIn;
        binding.signedOutGroup.setVisibility(signedIn ? View.GONE : View.VISIBLE);
        binding.toolsRow.setVisibility(signedIn ? View.VISIBLE : View.GONE);
        binding.modeToggle.setVisibility(signedIn ? View.VISIBLE : View.GONE);
        showMode();
    }

    /** Shows the list or the form (nothing when signed out) and keeps the toggle in step. */
    private void showMode() {
        boolean browsing = viewModel.isBrowsing();
        binding.modeToggle.check(browsing ? R.id.mode_browse : R.id.mode_report);
        binding.browseContainer.setVisibility(signedIn && browsing ? View.VISIBLE : View.GONE);
        binding.formContainer.setVisibility(signedIn && !browsing ? View.VISIBLE : View.GONE);
    }
}
