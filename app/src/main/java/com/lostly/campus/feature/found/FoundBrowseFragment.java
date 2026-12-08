package com.lostly.campus.feature.found;

import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.OneShotPreDrawListener;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.databinding.FragmentFoundBrowseBinding;
import com.lostly.campus.databinding.ItemFoundFilterChipBinding;
import com.lostly.campus.databinding.ItemFoundReportBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.ReportLabels;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** "Browse": lists found items from the 50 newest reports with search and filters, plus the "Thanks!" message. */
public class FoundBrowseFragment extends Fragment {
    private FragmentFoundBrowseBinding binding;
    private FoundViewModel viewModel;
    private ListenerRegistration foundListener;
    /** The found items from the last snapshot, filtered in memory; null while loading or after an error. */
    @Nullable private List<FoundList.Report> allReports;

    public FoundBrowseFragment() { super(R.layout.fragment_found_browse); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentFoundBrowseBinding.bind(view);
        viewModel = new ViewModelProvider(requireParentFragment()).get(FoundViewModel.class);
        viewModel.status().observe(getViewLifecycleOwner(), this::showSaved);
        setUpFilters();

        if (!FirebaseProvider.isConfigured(requireContext())) return;
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> {
            if (user != null) startFoundList();
            else stopFoundList();
        });
    }

    @Override
    public void onDestroyView() {
        stopFoundList();
        allReports = null;
        binding = null;
        super.onDestroyView();
    }

    // ---- "Thanks!" message: at the top of the list, scrolled into view ----

    private void showSaved(FoundViewModel.Status status) {
        boolean saved = status == FoundViewModel.Status.SAVED;
        binding.savedMessage.setVisibility(saved ? View.VISIBLE : View.GONE);
        if (saved) OneShotPreDrawListener.add(binding.savedMessage, this::scrollToSavedMessage);
    }

    /** Runs once the message is laid out, so the screen's ScrollView knows where it is. */
    private void scrollToSavedMessage() {
        if (binding == null) return;
        View message = binding.savedMessage;
        message.requestRectangleOnScreen(new Rect(0, 0, message.getWidth(), message.getHeight()));
    }

    // ---- Filters: values live in FoundViewModel; changing one re-filters the last snapshot ----

    private void setUpFilters() {
        binding.searchInput.setText(viewModel.searchQuery);
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable text) {
                viewModel.searchQuery = text.toString();
                showFiltered();
            }
        });

        addCategoryChip("", getString(R.string.found_filter_all));
        for (String key : FoundForm.CATEGORIES) addCategoryChip(key, ReportLabels.category(key));
        binding.categoryChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            viewModel.filterCategory = (String) group.findViewById(checkedIds.get(0)).getTag();
            showFiltered();
        });

        binding.hideReturned.setChecked(viewModel.hideReturned);
        binding.hideReturned.setOnCheckedChangeListener((button, checked) -> {
            viewModel.hideReturned = checked;
            showFiltered();
        });

        binding.clearFilters.setOnClickListener(v -> clearFilters());
    }

    /** The tag holds the category key ("" for All), so the checked chip tells which key is picked. */
    private void addCategoryChip(String key, String label) {
        Chip chip = ItemFoundFilterChipBinding.inflate(getLayoutInflater(), binding.categoryChips, false).getRoot();
        chip.setId(View.generateViewId());
        chip.setTag(key);
        chip.setText(label);
        binding.categoryChips.addView(chip);
        if (key.equals(viewModel.filterCategory)) binding.categoryChips.check(chip.getId());
    }

    private void clearFilters() {
        viewModel.clearFilters();
        binding.searchInput.setText(null);
        binding.categoryChips.check(binding.categoryChips.getChildAt(0).getId());
        binding.hideReturned.setChecked(false);
        showFiltered();
    }

    // ---- Found list: the 50 newest reports, keeping only found ones ----

    /**
     * Reports can only be read when signed in (see firestore.rules), so this runs only then.
     * The guard stops a second listener when the signed-in user is reported again.
     */
    private void startFoundList() {
        if (foundListener != null) return;
        showListLoading();
        foundListener = new ItemRepository().latest().addSnapshotListener((snapshot, error) -> {
            if (binding == null) return;
            if (error != null || snapshot == null) showListMessage(R.string.found_list_error);
            else showReports(toReports(snapshot.getDocuments()));
        });
    }

    private void stopFoundList() {
        if (foundListener == null) return;
        foundListener.remove();
        foundListener = null;
    }

    private static List<FoundList.Report> toReports(List<DocumentSnapshot> documents) {
        List<FoundList.Report> reports = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            reports.add(new FoundList.Report(
                    document.getId(),
                    document.getString("type"),
                    document.getString("title"),
                    document.getString("description"),
                    document.getString("category"),
                    document.getString("location"),
                    document.getString("eventDate"),
                    document.getString("status")));
        }
        return FoundList.onlyFound(reports);
    }

    private void showListLoading() {
        allReports = null;
        showListMessage(R.string.found_list_loading);
        binding.listProgress.setVisibility(View.VISIBLE);
    }

    private void showListMessage(@StringRes int message) {
        allReports = null;
        binding.foundList.removeAllViews();
        binding.listProgress.setVisibility(View.GONE);
        binding.resultCount.setVisibility(View.GONE);
        binding.clearFilters.setVisibility(View.GONE);
        binding.listMessage.setText(message);
        binding.listMessage.setVisibility(View.VISIBLE);
    }

    private void showReports(List<FoundList.Report> reports) {
        if (reports.isEmpty()) {
            showListMessage(R.string.found_list_empty);
            return;
        }
        allReports = reports;
        showFiltered();
    }

    /** Shows the rows that pass the filters, the "Showing X of Y" line, or the no-match message. */
    private void showFiltered() {
        if (binding == null || allReports == null) return;
        List<FoundList.Report> shown = FoundList.filter(
                allReports, viewModel.searchQuery, viewModel.filterCategory, viewModel.hideReturned);
        boolean none = shown.isEmpty();
        binding.listProgress.setVisibility(View.GONE);
        binding.resultCount.setText(getResources().getQuantityString(
                R.plurals.found_showing_count, allReports.size(), shown.size(), allReports.size()));
        binding.resultCount.setVisibility(View.VISIBLE);
        binding.listMessage.setText(R.string.found_no_matches);
        binding.listMessage.setVisibility(none ? View.VISIBLE : View.GONE);
        binding.clearFilters.setVisibility(none ? View.VISIBLE : View.GONE);
        binding.foundList.removeAllViews();
        Locale locale = Locale.getDefault();
        for (FoundList.Report report : shown) addRow(report, locale);
    }

    private void addRow(FoundList.Report report, Locale locale) {
        ItemFoundReportBinding row = ItemFoundReportBinding.inflate(getLayoutInflater(), binding.foundList, false);
        row.reportTitle.setText(report.title);
        row.reportDetails.setText(FoundList.details(report, locale));
        row.reportReturned.setVisibility(FoundList.isReturned(report) ? View.VISIBLE : View.GONE);
        binding.foundList.addView(row.getRoot());
    }
}
