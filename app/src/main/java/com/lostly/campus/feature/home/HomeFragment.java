package com.lostly.campus.feature.home;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentWorkspaceBinding;

public class HomeFragment extends Fragment {
    public HomeFragment() { super(R.layout.fragment_workspace); }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentWorkspaceBinding binding = FragmentWorkspaceBinding.bind(view);
        binding.title.setText(R.string.home_title);
        binding.body.setText(R.string.home_body);
        binding.status.setText(getString(R.string.starter_status) + "\n\n" +
                getString(FirebaseProvider.isConfigured(requireContext()) ? R.string.firebase_ready : R.string.firebase_missing));
    }
}
