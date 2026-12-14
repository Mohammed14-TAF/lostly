package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.snackbar.Snackbar;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentLostListBinding;

/**
 * The Lost tab's first screen: lost reports among the 50 newest reports, with loading, waiting,
 * empty and error states. The "Report lost item" button opens the form on top of the list.
 */
public class LostListFragment extends Fragment {
    private FragmentLostListBinding binding;
    private LostListViewModel model;
    private LostReportAdapter adapter;

    public LostListFragment() { super(R.layout.fragment_lost_list); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentLostListBinding.bind(view);
        model = new ViewModelProvider(this).get(LostListViewModel.class);
        LostReportAdapter cards = new LostReportAdapter();
        adapter = cards;
        binding.lostList.setAdapter(cards);
        cards.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onItemRangeInserted(int start, int count) {
                // A new report arrives at the top. RecyclerView keeps the old first card in place, which
                // would hide the new one above the screen, so scroll up when the list was showing the top.
                // The first fill (count == all items) is skipped to keep the position restored after rotation.
                if (binding == null || start != 0 || cards.getItemCount() == count) return;
                LinearLayoutManager layout = (LinearLayoutManager) binding.lostList.getLayoutManager();
                if (layout != null && layout.findFirstVisibleItemPosition() == 0) binding.lostList.scrollToPosition(0);
            }
        });

        binding.lostAdd.setOnClickListener(v -> openForm());
        binding.lostRetry.setOnClickListener(v -> model.retry());

        // The form sends this after a successful post, then closes; it arrives once the list is back on screen.
        getParentFragmentManager().setFragmentResultListener(LostFormFragment.RESULT_POSTED, getViewLifecycleOwner(),
                (key, result) -> Snackbar.make(binding.getRoot(), R.string.lost_posted, Snackbar.LENGTH_LONG)
                        .setAnchorView(binding.lostAdd) // above the button, not over it
                        .show());

        model.reports().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onDestroyView() {
        binding.lostList.setAdapter(null);
        adapter = null;
        binding = null;
        super.onDestroyView();
    }

    private void openForm() {
        // Back (see LostFragment) closes the form and shows this list again.
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(getId(), new LostFormFragment())
                .addToBackStack(null)
                .commit();
    }

    private void render(LostListState state) {
        boolean loading = state.kind == LostListState.Kind.LOADING || state.kind == LostListState.Kind.WAITING;
        boolean content = state.kind == LostListState.Kind.CONTENT;
        binding.lostListProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.lostList.setVisibility(content ? View.VISIBLE : View.GONE);
        binding.lostRetry.setVisibility(state.kind == LostListState.Kind.ERROR ? View.VISIBLE : View.GONE);
        adapter.submitList(state.reports);

        int message;
        switch (state.kind) {
            case LOADING: message = R.string.lost_list_loading; break;
            case WAITING: message = R.string.lost_list_waiting; break;
            case EMPTY: message = R.string.lost_list_empty; break;
            case ERROR: message = R.string.lost_list_error; break;
            default: message = 0;
        }
        binding.lostListMessage.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
        if (message != 0) binding.lostListMessage.setText(message);
    }
}
