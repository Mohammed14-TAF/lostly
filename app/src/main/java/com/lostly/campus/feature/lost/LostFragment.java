package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentWorkspaceBinding;

/** Member 2: replace this workspace with lost-report forms and lists. */
public class LostFragment extends Fragment {
    public LostFragment() { super(R.layout.fragment_workspace); }
    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentWorkspaceBinding binding = FragmentWorkspaceBinding.bind(view);
        binding.title.setText(R.string.lost_title);
        binding.body.setText(R.string.lost_body);
        binding.status.setText(R.string.feature_pending);
    }
}
