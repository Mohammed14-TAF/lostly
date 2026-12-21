package com.lostly.campus.feature.found;

import android.view.View;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundHandoverBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.Tabs;

/**
 * The form's "Show my email" checkbox. Its value lives in FoundViewModel (survives rotation).
 * Until the account email is verified the box is disabled and a button leads to the Account tab.
 */
final class FoundShareEmailOption {
    private final FragmentFoundHandoverBinding binding;

    FoundShareEmailOption(Fragment fragment, FragmentFoundHandoverBinding binding, FoundViewModel viewModel) {
        this.binding = binding;
        FirebaseUser user = Session.currentUser(fragment.requireContext());
        boolean verified = user != null && user.isEmailVerified();
        if (!verified) viewModel.shareEmail = false;

        binding.shareEmail.setEnabled(verified);
        binding.shareEmail.setChecked(viewModel.shareEmail);
        binding.shareEmail.setOnCheckedChangeListener((box, checked) -> viewModel.shareEmail = checked);
        binding.shareEmailUnverified.setVisibility(verified ? View.GONE : View.VISIBLE);
        binding.openAccount.setOnClickListener(v -> Tabs.open(fragment, R.id.nav_account));
    }

    /** Unticks the box after a report is posted. */
    void reset() {
        binding.shareEmail.setChecked(false);
    }
}
