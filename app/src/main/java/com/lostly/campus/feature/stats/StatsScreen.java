package com.lostly.campus.feature.stats;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.lostly.campus.R;
import com.lostly.campus.data.local.CategoryStatsRow;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.databinding.FragmentStatsBinding;
import com.lostly.campus.ui.StateMessage;
import java.util.List;
import java.util.Locale;

/** Full-screen category statistics: open lost and found totals, then a bar per category, with loading and empty states. */
public class StatsScreen extends DialogFragment {
    private static final String TAG = "stats_screen";

    private FragmentStatsBinding binding;

    /** Opens the screen over {@code host}; a second call while it is open is ignored. */
    public static void show(@NonNull Fragment host) {
        FragmentManager manager = host.getChildFragmentManager();
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        new StatsScreen().show(manager, TAG);
    }

    public StatsScreen() { super(R.layout.fragment_stats); }

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        setStyle(STYLE_NORMAL, R.style.Theme_Lostly);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        Dialog dialog = super.onCreateDialog(state);
        dialog.setCanceledOnTouchOutside(false);
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentStatsBinding.bind(view);
        StatsAdapter adapter = new StatsAdapter();
        binding.statsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.statsList.setAdapter(adapter);
        binding.statsClose.setOnClickListener(v -> dismiss());
        StateMessage.show(binding.statsEmpty, R.drawable.ic_bar_chart, getText(R.string.stats_empty));
        showLoading();
        LostlyDatabase.get(requireContext()).stats().perCategory()
                .observe(getViewLifecycleOwner(), rows -> showRows(adapter, rows));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void showLoading() {
        binding.statsLoading.setVisibility(View.VISIBLE);
        binding.statsEmpty.setVisibility(View.GONE);
        binding.statsTotals.setVisibility(View.GONE);
        binding.statsList.setVisibility(View.GONE);
    }

    private void showRows(StatsAdapter adapter, List<CategoryStatsRow> rows) {
        boolean empty = StatsMath.isEmpty(rows);
        // Formatted like the %d numbers in the rows, so Arabic shows the same digits in both places.
        binding.statsTotalLost.setText(String.format(Locale.getDefault(), "%d", StatsMath.totalLost(rows)));
        binding.statsTotalFound.setText(String.format(Locale.getDefault(), "%d", StatsMath.totalFound(rows)));
        adapter.submit(rows, StatsMath.maxTotal(rows));
        binding.statsLoading.setVisibility(View.GONE);
        binding.statsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.statsTotals.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.statsList.setVisibility(empty ? View.GONE : View.VISIBLE);
    }
}
