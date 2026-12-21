package com.lostly.campus.feature.found;

import androidx.fragment.app.Fragment;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundFormBinding;
import com.lostly.campus.feature.home.ReportLabels;
import java.time.LocalDate;
import java.util.Locale;

/** The form's date field: picked with MaterialDatePicker, stored as YYYY-MM-DD in FoundViewModel, never in the future. */
final class FoundDateField {
    private static final String DATE_PICKER_TAG = "found_date_picker";

    private final Fragment fragment;
    private final FragmentFoundFormBinding binding;
    private final FoundViewModel viewModel;

    FoundDateField(Fragment fragment, FragmentFoundFormBinding binding, FoundViewModel viewModel) {
        this.fragment = fragment;
        this.binding = binding;
        this.viewModel = viewModel;
        binding.dateInput.setOnClickListener(v -> openPicker());
        binding.dateLayout.setEndIconOnClickListener(v -> openPicker());
        show();
        // After rotation the picker may still be open: reconnect it to this new screen.
        Object open = fragment.getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG);
        if (open instanceof MaterialDatePicker) listenTo(castPicker(open));
    }

    /** Shows the date kept in the ViewModel (empty after a report is posted). */
    void show() {
        binding.dateInput.setText(ReportLabels.date(viewModel.eventDate, Locale.getDefault()));
    }

    private void openPicker() {
        if (fragment.getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG) != null) return;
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
        picker.show(fragment.getChildFragmentManager(), DATE_PICKER_TAG);
    }

    @SuppressWarnings("unchecked")
    private static MaterialDatePicker<Long> castPicker(Object picker) {
        return (MaterialDatePicker<Long>) picker;
    }

    /** The picker outlives this screen on rotation, so the result goes to the ViewModel and to the view only if it is still shown. */
    private void listenTo(MaterialDatePicker<Long> picker) {
        picker.clearOnPositiveButtonClickListeners();
        picker.addOnPositiveButtonClickListener(millis -> {
            if (millis == null) return;
            viewModel.eventDate = FoundForm.isoDateFromPickerMillis(millis);
            if (fragment.getView() == null) return;
            binding.dateLayout.setError(null);
            show();
        });
    }
}
