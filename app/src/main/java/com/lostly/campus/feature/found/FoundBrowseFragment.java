package com.lostly.campus.feature.found;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.databinding.FragmentFoundBrowseBinding;
import com.lostly.campus.databinding.ItemFoundReportBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.StateMessage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** "Browse": lists found items from the 50 newest reports with search and filters, plus the "Thanks!" message. Tapping a row opens its details. */
public class FoundBrowseFragment extends Fragment {
    private FragmentFoundBrowseBinding binding;
    private FoundViewModel viewModel;
    private ListenerRegistration foundListener;
    /**
     * The found items from the last snapshot, filtered in memory; null while loading or after an error.
     * found_list holds one row per item in the same order, so row i belongs to allReports.get(i).
     */
    @Nullable private List<FoundList.Report> allReports;
    /** Remembers searches and shows them under the search box; set in onViewCreated. */
    private FoundRecentSearches recents;

    public FoundBrowseFragment() { super(R.layout.fragment_found_browse); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentFoundBrowseBinding.bind(view);
        viewModel = new ViewModelProvider(requireParentFragment()).get(FoundViewModel.class);
        viewModel.status().observe(getViewLifecycleOwner(), this::showSaved);
        // Filters live in FoundViewModel; changing one re-filters the last snapshot.
        FoundFilterBar filters = new FoundFilterBar(binding, viewModel, getLayoutInflater(), this::onFiltersChanged);
        recents = new FoundRecentSearches(this, binding, viewModel, filters::apply);

        if (!FirebaseProvider.isConfigured(requireContext())) return;
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> {
            recents.setSignedIn(user != null);
            if (user != null) startFoundList();
            else stopFoundList();
        });
    }

    @Override
    public void onDestroyView() {
        recents.stop();
        recents = null;
        stopFoundList();
        allReports = null;
        binding = null;
        super.onDestroyView();
    }

    private void onFiltersChanged() {
        showFiltered();
        if (recents != null) recents.onTextChanged();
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
            if (error != null || snapshot == null) showListMessage(StateMessage.Kind.ERROR, R.string.found_list_error);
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
                    document.getString("status"),
                    document.getString("ownerId"),
                    document.getString("contactEmail"),
                    document.getString("contactWhatsapp"),
                    document.getString("handover"),
                    document.getString("dropoffPlace"),
                    document.getString("dropoffNote")));
        }
        return FoundList.onlyFound(reports);
    }

    private void showListLoading() {
        allReports = null;
        showListMessage(StateMessage.Kind.LOADING, R.string.found_list_loading);
        binding.listProgress.setVisibility(View.VISIBLE);
    }

    private void showListMessage(StateMessage.Kind kind, @StringRes int message) {
        allReports = null;
        binding.foundList.removeAllViews();
        binding.listProgress.setVisibility(View.GONE);
        binding.resultCount.setVisibility(View.GONE);
        binding.clearFilters.setVisibility(View.GONE);
        StateMessage.show(binding.listMessage, kind, message);
    }

    private void showReports(List<FoundList.Report> reports) {
        if (reports.isEmpty()) {
            showListMessage(StateMessage.Kind.EMPTY, R.string.found_list_empty);
            return;
        }
        allReports = reports;
        // Rows are made once per snapshot; typing in the search box only shows or hides them.
        binding.foundList.removeAllViews();
        Locale locale = Locale.getDefault();
        String openDetails = getString(R.string.found_show_details);
        for (FoundList.Report report : reports) addRow(report, locale, openDetails);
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
        if (none) StateMessage.show(binding.listMessage, StateMessage.Kind.NO_MATCHES, R.string.found_no_matches);
        else binding.listMessage.setVisibility(View.GONE);
        binding.clearFilters.setVisibility(none ? View.VISIBLE : View.GONE);
        // filter() returns the same Report objects, so a set of them tells which rows stay visible.
        Set<FoundList.Report> visible = new HashSet<>(shown);
        for (int i = 0; i < allReports.size(); i++) {
            binding.foundList.getChildAt(i).setVisibility(visible.contains(allReports.get(i)) ? View.VISIBLE : View.GONE);
        }
    }

    private void addRow(FoundList.Report report, Locale locale, String openDetails) {
        ItemFoundReportBinding row = ItemFoundReportBinding.inflate(getLayoutInflater(), binding.foundList, false);
        row.reportIcon.setImageResource(CategoryUi.icon(report.category));
        row.reportTitle.setText(report.title);
        row.reportDetails.setText(FoundList.details(report, locale));
        row.reportReturned.setVisibility(FoundList.isReturned(report) ? View.VISIBLE : View.GONE);
        View root = row.getRoot();
        root.setOnClickListener(v -> FoundDetailsSheet.show(getChildFragmentManager(), report));
        ViewCompat.replaceAccessibilityAction(root, AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                openDetails, null);
        binding.foundList.addView(root);
    }
}
