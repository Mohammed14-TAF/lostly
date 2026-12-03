package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentWorkspaceBinding;

/** Member 3: replace this workspace with found reports, search, and details. */
public class FoundFragment extends Fragment {
    public FoundFragment() { super(R.layout.fragment_workspace); }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentWorkspaceBinding binding = FragmentWorkspaceBinding.bind(view);
        binding.title.setText(R.string.found_title);
        binding.body.setText(R.string.found_body);
        binding.status.setText(R.string.feature_pending);
    }
}
