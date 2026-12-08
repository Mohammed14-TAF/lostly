package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.ItemRepository;
import com.lostly.campus.databinding.FragmentFoundBinding;
import com.lostly.campus.databinding.ItemFoundReportBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.home.Tabs;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Member 3: the Found tab. "Browse" lists found reports, "Report found item" shows the form.
 * Search and item details come in later PRs.
 */
public class FoundFragment extends Fragment {
    private static final String DATE_PICKER_TAG = "found_date_picker";

    private FragmentFoundBinding binding;
    private FoundViewModel viewModel;
    private ListenerRegistration foundListener;

    public FoundFragment() { super(R.layout.fragment_found); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentFoundBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FoundViewModel.class);

        binding.signIn.setOnClickListener(v -> Tabs.open(this, R.id.nav_account));
        setUpCategory();
        setUpDate();
        binding.submit.setOnClickListener(v -> submit());
        setUpModeToggle();
        viewModel.status().observe(getViewLifecycleOwner(), this::render);

        if (!FirebaseProvider.isConfigured(requireContext())) {
            binding.signedOutMessage.setText(R.string.firebase_missing);
            binding.signIn.setVisibility(View.GONE);
            showSignedIn(false);
            return;
        }
        showSignedIn(Session.isSignedIn(requireContext()));
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> {
            showSignedIn(user != null);
            if (user != null) startFoundList();
            else stopFoundList();
        });
    }

    @Override
    public void onDestroyView() {
        stopFoundList();
        binding = null;
        super.onDestroyView();
    }

    private void showSignedIn(boolean signedIn) {
        binding.signedOutGroup.setVisibility(signedIn ? View.GONE : View.VISIBLE);
        binding.modeToggle.setVisibility(signedIn ? View.VISIBLE : View.GONE);
        if (signedIn) {
            showMode();
        } else {
            binding.browseGroup.setVisibility(View.GONE);
            binding.formGroup.setVisibility(View.GONE);
        }
    }

    // ---- Browse / Report switch ----

    private void setUpModeToggle() {
        binding.modeToggle.check(viewModel.browsing ? R.id.mode_browse : R.id.mode_report);
        binding.modeToggle.addOnButtonCheckedListener((group, buttonId, checked) -> {
            if (!checked) return;
            viewModel.browsing = buttonId == R.id.mode_browse;
            showMode();
        });
    }

    private void showMode() {
        binding.browseGroup.setVisibility(viewModel.browsing ? View.VISIBLE : View.GONE);
        binding.formGroup.setVisibility(viewModel.browsing ? View.GONE : View.VISIBLE);
    }

    private void showBrowse() {
        viewModel.browsing = true;
        binding.modeToggle.check(R.id.mode_browse);
        showMode();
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
                    document.getString("category"),
                    document.getString("location"),
                    document.getString("eventDate"),
                    document.getString("status")));
        }
        return FoundList.onlyFound(reports);
    }

    private void showListLoading() {
        binding.foundList.removeAllViews();
        binding.listProgress.setVisibility(View.VISIBLE);
        binding.listMessage.setText(R.string.found_list_loading);
        binding.listMessage.setVisibility(View.VISIBLE);
    }

    private void showListMessage(@StringRes int message) {
        binding.foundList.removeAllViews();
        binding.listProgress.setVisibility(View.GONE);
        binding.listMessage.setText(message);
        binding.listMessage.setVisibility(View.VISIBLE);
    }

    private void showReports(List<FoundList.Report> reports) {
        if (reports.isEmpty()) {
            showListMessage(R.string.found_list_empty);
            return;
        }
        binding.listProgress.setVisibility(View.GONE);
        binding.listMessage.setVisibility(View.GONE);
        binding.foundList.removeAllViews();
        Locale locale = Locale.getDefault();
        for (FoundList.Report report : reports) {
            ItemFoundReportBinding row = ItemFoundReportBinding.inflate(getLayoutInflater(), binding.foundList, false);
            row.reportTitle.setText(report.title);
            row.reportDetails.setText(FoundList.details(report, locale));
            row.reportReturned.setVisibility(FoundList.isReturned(report) ? View.VISIBLE : View.GONE);
            binding.foundList.addView(row.getRoot());
        }
    }

    // ---- Category: a fixed list of agreed keys, shown as readable labels ----

    private void setUpCategory() {
        List<String> labels = new ArrayList<>();
        for (String key : FoundForm.CATEGORIES) labels.add(ReportLabels.category(key));
        binding.categoryInput.setAdapter(new AllItemsAdapter(labels));
        binding.categoryInput.setOnItemClickListener((parent, item, position, id) -> {
            viewModel.categoryKey = FoundForm.CATEGORIES.get(position);
            binding.categoryLayout.setError(null);
        });
        // Restore the picked category after rotation without opening the list.
        binding.categoryInput.setText(ReportLabels.category(viewModel.categoryKey), false);
    }

    /** Always lists every category, even after rotation restores a picked one into the field. */
    private final class AllItemsAdapter extends ArrayAdapter<String> {
        private final List<String> items;

        AllItemsAdapter(List<String> items) {
            super(requireContext(), android.R.layout.simple_list_item_1, new ArrayList<>(items));
            this.items = items;
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override protected FilterResults performFiltering(CharSequence constraint) {
                    FilterResults results = new FilterResults();
                    results.values = items;
                    results.count = items.size();
                    return results;
                }

                @Override protected void publishResults(CharSequence constraint, FilterResults results) {
                    notifyDataSetChanged();
                }
            };
        }
    }

    // ---- Date: picked with MaterialDatePicker, stored as YYYY-MM-DD, never in the future ----

    private void setUpDate() {
        binding.dateInput.setOnClickListener(v -> openDatePicker());
        binding.dateLayout.setEndIconOnClickListener(v -> openDatePicker());
        showDate();
        // After rotation the picker may still be open: reconnect it to this new screen.
        Object open = getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG);
        if (open instanceof MaterialDatePicker) listenTo(castPicker(open));
    }

    private void openDatePicker() {
        if (getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG) != null) return;
        long latest = FoundForm.latestPickerMillis(LocalDate.now());
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setEnd(latest)
                .setValidator(DateValidatorPointBackward.before(latest))
                .build();
        long selection = viewModel.eventDate.isEmpty()
                ? latest : FoundForm.pickerMillisFromIsoDate(viewModel.eventDate);
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.found_pick_date)
                .setCalendarConstraints(constraints)
                .setSelection(selection)
                .build();
        listenTo(picker);
        picker.show(getChildFragmentManager(), DATE_PICKER_TAG);
    }

    @SuppressWarnings("unchecked")
    private static MaterialDatePicker<Long> castPicker(Object picker) {
        return (MaterialDatePicker<Long>) picker;
    }

    private void listenTo(MaterialDatePicker<Long> picker) {
        picker.clearOnPositiveButtonClickListeners();
        picker.addOnPositiveButtonClickListener(millis -> {
            if (millis == null) return;
            viewModel.eventDate = FoundForm.isoDateFromPickerMillis(millis);
            if (binding == null) return;
            binding.dateLayout.setError(null);
            showDate();
        });
    }

    private void showDate() {
        binding.dateInput.setText(ReportLabels.date(viewModel.eventDate, Locale.getDefault()));
    }

    // ---- Submit ----

    private void submit() {
        if (viewModel.isSaving()) return;
        clearErrors();
        ItemDraft draft = FoundForm.draft(
                text(binding.titleInput.getText()),
                text(binding.descriptionInput.getText()),
                viewModel.categoryKey,
                text(binding.locationInput.getText()),
                viewModel.eventDate);
        try {
            FoundForm.validate(draft, LocalDate.now());
        } catch (IllegalArgumentException invalid) {
            showError(invalid);
            return;
        }
        viewModel.submit(draft);
    }

    private static String text(@Nullable Editable value) {
        return value == null ? "" : value.toString();
    }

    private void clearErrors() {
        for (TextInputLayout layout : new TextInputLayout[] {binding.titleLayout, binding.descriptionLayout,
                binding.categoryLayout, binding.locationLayout, binding.dateLayout}) {
            layout.setError(null);
        }
        binding.status.setText(null);
    }

    private void showError(IllegalArgumentException invalid) {
        switch (FoundForm.fieldFor(invalid)) {
            case TITLE: markField(binding.titleLayout, R.string.found_error_title); break;
            case DESCRIPTION: markField(binding.descriptionLayout, R.string.found_error_description); break;
            case CATEGORY: markField(binding.categoryLayout, R.string.found_error_category); break;
            case LOCATION: markField(binding.locationLayout, R.string.found_error_location); break;
            case DATE:
                boolean future = FoundForm.isFuture(viewModel.eventDate, LocalDate.now());
                markField(binding.dateLayout, future ? R.string.found_error_future_date : R.string.found_error_date);
                break;
            default: binding.status.setText(R.string.found_error_other);
        }
    }

    private void markField(TextInputLayout layout, @StringRes int message) {
        layout.setError(getString(message));
        layout.requestFocus();
    }

    private void render(FoundViewModel.Status status) {
        boolean saving = status == FoundViewModel.Status.SAVING;
        binding.progress.setVisibility(saving ? View.VISIBLE : View.GONE);
        binding.submit.setEnabled(!saving);
        switch (status) {
            case SAVING: binding.status.setText(R.string.found_saving); break;
            case SAVED:
                if (viewModel.takeClearForm()) {
                    clearForm();
                    showBrowse();
                }
                binding.status.setText(R.string.found_saved);
                break;
            case FAILED: binding.status.setText(R.string.found_failed); break;
            case SIGNED_OUT: binding.status.setText(R.string.found_signed_out); break;
            default: break;
        }
    }

    private void clearForm() {
        binding.titleInput.setText(null);
        binding.descriptionInput.setText(null);
        binding.locationInput.setText(null);
        binding.categoryInput.setText(null, false);
        showDate();
        binding.titleInput.clearFocus();
    }
}
