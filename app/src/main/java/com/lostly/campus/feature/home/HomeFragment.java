package com.lostly.campus.feature.home;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.databinding.FragmentHomeBinding;
import com.lostly.campus.databinding.ItemHomeReportBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.StateMessage;
import java.util.List;
import java.util.Locale;

/** The first screen: sign-in status, shortcuts to the other tabs, and the newest reports. */
public class HomeFragment extends Fragment {
    private static final int RECENT_COUNT = 5;

    private FragmentHomeBinding binding;
    private ListenerRegistration recentListener;

    public HomeFragment() { super(R.layout.fragment_home); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentHomeBinding.bind(view);
        binding.openLost.setOnClickListener(v -> Tabs.open(this, R.id.nav_lost));
        binding.openFound.setOnClickListener(v -> Tabs.open(this, R.id.nav_found));
        binding.openAccount.setOnClickListener(v -> Tabs.open(this, R.id.nav_account));

        if (!FirebaseProvider.isConfigured(requireContext())) {
            binding.accountStatus.setText(R.string.firebase_missing);
            binding.openAccount.setVisibility(View.GONE);
            showRecentSection(false);
            return;
        }
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                binding.accountStatus.setText(getString(R.string.home_signed_in, user.getEmail()));
                binding.openAccount.setText(R.string.home_open_profile);
                startRecentReports();
            } else {
                binding.accountStatus.setText(R.string.home_signed_out);
                binding.openAccount.setText(R.string.home_sign_in);
                stopRecentReports();
                showRecentSection(false);
            }
        });
    }

    @Override
    public void onDestroyView() {
        stopRecentReports();
        binding = null;
        super.onDestroyView();
    }

    /** Reports can only be read when signed in (see firestore.rules), so this runs only then. */
    private void startRecentReports() {
        if (recentListener != null) return;
        showRecentSection(true);
        recentListener = new ItemRepository().latest().limit(RECENT_COUNT)
                .addSnapshotListener((snapshot, error) -> {
                    if (binding == null) return;
                    if (error != null || snapshot == null) showRecentMessage(StateMessage.Kind.ERROR, R.string.home_recent_error);
                    else showReports(snapshot.getDocuments());
                });
    }

    private void stopRecentReports() {
        if (recentListener == null) return;
        recentListener.remove();
        recentListener = null;
    }

    private void showRecentSection(boolean visible) {
        binding.recentTitle.setVisibility(visible ? View.VISIBLE : View.GONE);
        binding.recentList.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            binding.recentList.removeAllViews();
            binding.recentMessage.setVisibility(View.GONE);
        }
    }

    private void showRecentMessage(StateMessage.Kind kind, @StringRes int message) {
        binding.recentList.removeAllViews();
        StateMessage.show(binding.recentMessage, kind, message);
    }

    private void showReports(List<DocumentSnapshot> reports) {
        if (reports.isEmpty()) {
            showRecentMessage(StateMessage.Kind.EMPTY, R.string.home_recent_empty);
            return;
        }
        binding.recentMessage.setVisibility(View.GONE);
        binding.recentList.removeAllViews();
        Locale locale = Locale.getDefault();
        for (DocumentSnapshot report : reports) {
            boolean lost = "lost".equals(report.getString("type"));
            String category = report.getString("category");
            ItemHomeReportBinding row = ItemHomeReportBinding.inflate(getLayoutInflater(), binding.recentList, false);
            row.reportIcon.setImageResource(CategoryUi.icon(category));
            row.reportTitle.setText(report.getString("title"));
            row.reportDetails.setText(ReportLabels.join(
                    getString(lost ? R.string.lost : R.string.found),
                    CategoryUi.label(category, locale),
                    CampusPlaces.label(report.getString("location"), locale),
                    ReportLabels.date(report.getString("eventDate"), locale)));
            row.getRoot().setOnClickListener(v -> Tabs.open(this, lost ? R.id.nav_lost : R.id.nav_found));
            binding.recentList.addView(row.getRoot());
        }
    }
}
