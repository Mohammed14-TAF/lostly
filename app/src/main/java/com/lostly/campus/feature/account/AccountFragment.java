package com.lostly.campus.feature.account;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentAccountBinding;

public class AccountFragment extends Fragment {
    public AccountFragment() { super(R.layout.fragment_account); }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentAccountBinding binding = FragmentAccountBinding.bind(view);
        if (!FirebaseProvider.isConfigured(requireContext())) {
            binding.status.setText(R.string.firebase_missing);
            binding.signIn.setEnabled(false);
            binding.register.setEnabled(false);
            binding.signOut.setEnabled(false);
            return;
        }
        AccountViewModel model = new ViewModelProvider(this).get(AccountViewModel.class);
        model.status().observe(getViewLifecycleOwner(), status -> {
            FirebaseUser user = model.currentUser();
            boolean busy = status == AccountViewModel.Status.WORKING;
            binding.signIn.setEnabled(!busy && user == null);
            binding.register.setEnabled(!busy && user == null);
            binding.signOut.setEnabled(!busy && user != null);
            binding.email.setEnabled(!busy && user == null);
            binding.password.setEnabled(!busy && user == null);
            if (busy) binding.status.setText(R.string.auth_working);
            else if (user != null) {
                binding.password.setText("");
                binding.status.setText(getString(R.string.signed_in_as, user.getEmail()));
            } else binding.status.setText(status == AccountViewModel.Status.ERROR ? R.string.auth_failure : R.string.account_body);
        });
        binding.signIn.setOnClickListener(v -> authenticate(binding, model, false));
        binding.register.setOnClickListener(v -> authenticate(binding, model, true));
        binding.signOut.setOnClickListener(v -> model.signOut());
    }
    private void authenticate(FragmentAccountBinding binding, AccountViewModel model, boolean register) {
        String email = binding.email.getText().toString().trim();
        String password = binding.password.getText().toString();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.length() < 6) {
            binding.status.setText(R.string.auth_invalid);
            return;
        }
        model.authenticate(email, password, register);
    }
}
