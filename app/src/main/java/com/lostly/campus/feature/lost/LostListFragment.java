package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentLostListBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.matches.MatchPermission;
import com.lostly.campus.ui.StateMessage;
import java.util.function.Consumer;

/**
 * The Lost tab's first screen: lost reports among the 50 newest reports, with loading, waiting,
 * empty and error states. Tapping a card opens its details, where it can be saved. The "Report lost item"
 * button opens the form on top of the list, and the signed-in user's own reports have Delete and, while open,
 * Mark returned and Edit (the same form, filled in). Deleting and marking returned ask first.
 */
public class LostListFragment extends Fragment {
    private FragmentLostListBinding binding;
    private LostListViewModel model;
    private LostReportAdapter adapter;
    private final MatchPermission matchAlerts = new MatchPermission(this, () -> { });

    public LostListFragment() { super(R.layout.fragment_lost_list); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentLostListBinding.bind(view);
        model = new ViewModelProvider(this).get(LostListViewModel.class);
        FirebaseUser user = Session.currentUser(requireContext());
        String uid = user == null ? null : user.getUid();
        LostReportAdapter.OwnerActions ownerActions = new LostReportAdapter.OwnerActions() {
            @Override
            public void onMarkReturned(@NonNull LostReport report) {
                LostConfirmDialog.show(getChildFragmentManager(), LostConfirmDialog.Action.MARK_RETURNED, report);
            }

            @Override
            public void onEdit(@NonNull LostReport report) {
                openForm(LostFormFragment.edit(report));
            }

            @Override
            public void onDelete(@NonNull LostReport report) {
                LostConfirmDialog.show(getChildFragmentManager(), LostConfirmDialog.Action.DELETE, report);
            }
        };
        LostReportAdapter cards = new LostReportAdapter(uid,
                report -> LostDetailsSheet.show(getChildFragmentManager(), report), ownerActions);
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

        binding.lostAdd.setOnClickListener(v -> openForm(new LostFormFragment()));
        binding.lostRetry.setOnClickListener(v -> model.retry());

        // The form sends one of these after a successful save, then closes; it arrives once the list is back on screen.
        getParentFragmentManager().setFragmentResultListener(LostFormFragment.RESULT_POSTED, getViewLifecycleOwner(),
                (key, result) -> {
                    showMessage(R.string.lost_posted, Snackbar.LENGTH_LONG);
                    matchAlerts.askOnce(); // now an alert about a match makes sense
                });
        getParentFragmentManager().setFragmentResultListener(LostFormFragment.RESULT_UPDATED, getViewLifecycleOwner(),
                (key, result) -> showMessage(R.string.lost_updated, Snackbar.LENGTH_LONG));
        onConfirmed(LostConfirmDialog.Action.DELETE, model::delete);
        onConfirmed(LostConfirmDialog.Action.MARK_RETURNED, model::markReturned);

        model.reports().observe(getViewLifecycleOwner(), this::render);
        showProgress(model.deleting(), R.string.lost_deleting, R.string.lost_deleted, R.string.lost_delete_failed);
        showProgress(model.markingReturned(), R.string.lost_marking, R.string.lost_marked, R.string.lost_mark_failed);
    }

    @Override
    public void onDestroyView() {
        binding.lostList.setAdapter(null);
        adapter = null;
        binding = null;
        super.onDestroyView();
    }

    private void openForm(LostFormFragment form) {
        // Back (see LostFragment) closes the form and shows this list again.
        getParentFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(getId(), form)
                .addToBackStack(null)
                .commit();
    }

    /** Runs the change with the report's ID once the user confirms the question. */
    private void onConfirmed(LostConfirmDialog.Action action, Consumer<String> change) {
        getChildFragmentManager().setFragmentResultListener(action.resultKey(), getViewLifecycleOwner(),
                (key, result) -> {
                    String reportId = result.getString(LostConfirmDialog.REPORT_ID);
                    if (reportId != null) change.accept(reportId);
                });
    }

    private void showProgress(LostListViewModel.Change change, @StringRes int working, @StringRes int done,
                              @StringRes int failed) {
        change.status().observe(getViewLifecycleOwner(), status -> {
            switch (status) {
                case WORKING:
                    // Stays until the server answers: offline, that is when the phone reconnects.
                    showMessage(working, Snackbar.LENGTH_INDEFINITE);
                    break;
                case DONE:
                    showMessage(done, Snackbar.LENGTH_LONG);
                    change.resultShown();
                    break;
                case FAILED:
                    showMessage(failed, Snackbar.LENGTH_LONG);
                    change.resultShown();
                    break;
                default: // IDLE: leave the last message until it times out
            }
        });
    }

    private void showMessage(@StringRes int message, int duration) {
        Snackbar.make(binding.getRoot(), message, duration)
                .setAnchorView(binding.lostAdd) // above the button, not over it
                .show();
    }

    private void render(LostListState state) {
        boolean loading = state.kind == LostListState.Kind.LOADING || state.kind == LostListState.Kind.WAITING;
        boolean content = state.kind == LostListState.Kind.CONTENT;
        binding.lostListProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.lostList.setVisibility(content ? View.VISIBLE : View.GONE);
        binding.lostRetry.setVisibility(state.kind == LostListState.Kind.ERROR ? View.VISIBLE : View.GONE);
        adapter.submitList(state.reports);

        int message;
        StateMessage.Kind look = StateMessage.Kind.LOADING;
        switch (state.kind) {
            case LOADING: message = R.string.lost_list_loading; break;
            case WAITING: message = R.string.lost_list_waiting; break;
            case EMPTY: message = R.string.lost_list_empty; look = StateMessage.Kind.EMPTY; break;
            case ERROR: message = R.string.lost_list_error; look = StateMessage.Kind.ERROR; break;
            default: message = 0;
        }
        if (message == 0) binding.lostListMessage.setVisibility(View.GONE);
        else StateMessage.show(binding.lostListMessage, look, message);
    }
}
