package com.lostly.campus.feature.found;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import androidx.fragment.app.Fragment;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.data.local.SearchHistoryDao;
import com.lostly.campus.data.local.SearchHistoryRow;
import com.lostly.campus.databinding.FragmentFoundBrowseBinding;
import com.lostly.campus.databinding.ItemFoundRecentBinding;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.saved.SavedReportText;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Remembers the student's Found searches and shows the last ones under the search box.
 * A search is recorded 1.5 seconds after typing stops, or at once with the keyboard's Search key.
 * The list shows while the box has focus and is empty. Call {@link #stop()} in onDestroyView.
 */
final class FoundRecentSearches {
    private static final long TYPING_PAUSE_MS = 1500;
    private static final int SHOWN = 10;

    private final FragmentFoundBrowseBinding binding;
    private final FoundViewModel viewModel;
    private final SearchHistoryDao dao;
    private final BiConsumer<String, String> onPick;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable recordNow = this::record;
    private final Fragment fragment;
    private List<SearchHistoryRow> rows = Collections.emptyList();
    private boolean signedIn;

    /** {@code onPick} receives the query and category key ("" for All) of a tapped entry. */
    FoundRecentSearches(Fragment fragment, FragmentFoundBrowseBinding binding, FoundViewModel viewModel,
                        BiConsumer<String, String> onPick) {
        this.fragment = fragment;
        this.binding = binding;
        this.viewModel = viewModel;
        this.onPick = onPick;
        Context context = fragment.requireContext().getApplicationContext();
        dao = LostlyDatabase.get(context).searchHistory();
        dao.recent(SHOWN).observe(fragment.getViewLifecycleOwner(), list -> {
            rows = list;
            showRows();
        });
        binding.recentClear.setOnClickListener(v -> clearHistory());
        binding.searchInput.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            handler.removeCallbacks(recordNow);
            record();
            return false;
        });
        binding.searchInput.setOnFocusChangeListener((view, focused) -> {
            viewModel.searchFocused = focused;
            updateVisibility();
        });
        if (viewModel.searchFocused) binding.searchInput.requestFocus();
        updateVisibility();
    }

    /** Called whenever the search text changes: waits for a typing pause, then records. */
    void onTextChanged() {
        handler.removeCallbacks(recordNow);
        handler.postDelayed(recordNow, TYPING_PAUSE_MS);
        updateVisibility();
    }

    void setSignedIn(boolean signedIn) {
        this.signedIn = signedIn;
        if (!signedIn) viewModel.forgetLastRecorded();
        updateVisibility();
    }

    /** Removes the waiting record and the focus listener, so nothing runs after the view is gone. */
    void stop() {
        handler.removeCallbacks(recordNow);
        binding.searchInput.setOnFocusChangeListener(null);
        binding.searchInput.setOnEditorActionListener(null);
    }

    private void record() {
        if (!signedIn) return;
        String query = SearchHistoryRules.clean(String.valueOf(binding.searchInput.getText()));
        String category = viewModel.filterCategory.isEmpty() ? null : viewModel.filterCategory;
        if (!SearchHistoryRules.shouldRecord(query, category, viewModel.lastRecordedQuery, viewModel.lastRecordedCategory)) return;
        viewModel.lastRecordedQuery = query;
        viewModel.lastRecordedCategory = category == null ? "" : category;
        long now = System.currentTimeMillis();
        LostlyDatabase.WRITE_EXECUTOR.execute(() -> dao.record(query, category, now,
                SearchHistoryRules.idsOfSame(query, dao.withCategory(category))));
    }

    private void clearHistory() {
        viewModel.forgetLastRecorded();
        LostlyDatabase.WRITE_EXECUTOR.execute(dao::clear);
    }

    private void showRows() {
        binding.recentList.removeAllViews();
        Locale locale = Locale.getDefault();
        for (SearchHistoryRow row : rows) {
            ItemFoundRecentBinding item = ItemFoundRecentBinding.inflate(fragment.getLayoutInflater(), binding.recentList, false);
            item.getRoot().setText(label(row, locale));
            item.getRoot().setOnClickListener(v -> onPick.accept(row.query, row.categoryKey == null ? "" : row.categoryKey));
            binding.recentList.addView(item.getRoot());
        }
        updateVisibility();
    }

    /** "bag" or "bag · Bags" in the app's language. */
    private static String label(SearchHistoryRow row, Locale locale) {
        String category = row.categoryKey == null ? null
                : SavedReportText.categoryName(locale, row.categoryNameEn, row.categoryNameTr, row.categoryNameAr);
        return ReportLabels.join(row.query, category);
    }

    private void updateVisibility() {
        boolean show = signedIn && !rows.isEmpty() && viewModel.searchFocused
                && binding.searchInput.getText() != null && binding.searchInput.getText().length() == 0;
        binding.recentSearches.setVisibility(show ? View.VISIBLE : View.GONE);
    }
}
