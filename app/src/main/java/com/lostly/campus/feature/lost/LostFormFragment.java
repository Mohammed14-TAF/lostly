package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.lostly.campus.R;
import com.lostly.campus.data.Categories;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.databinding.FragmentLostFormBinding;
import com.lostly.campus.feature.home.ReportLabels;
import java.time.LocalDate;

/** Form for posting a lost report. Shown inside LostFragment once Firebase is ready and the user is signed in. */
public class LostFormFragment extends Fragment {
    private static final String DATE_PICKER_TAG = "lost_date_picker";

    private FragmentLostFormBinding binding;
    private LostFormViewModel model;

    public LostFormFragment() { super(R.layout.fragment_lost_form); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentLostFormBinding.bind(view);
        model = new ViewModelProvider(this).get(LostFormViewModel.class);

        // The team's shared category list: the key is stored, the label is what the rest of the app shows.
        binding.lostCategoryInput.setSimpleItems(categoryLabels());
        binding.lostCategoryInput.setOnItemClickListener((parent, item, position, id) -> {
            model.setCategoryKey(Categories.KEYS.get(position));
            binding.lostCategoryLayout.setError(null);
        });
        binding.lostDateInput.setOnClickListener(v -> openDatePicker());
        binding.lostSave.setOnClickListener(v -> submit());
        clearErrorWhenEdited(binding.lostTitleInput, binding.lostTitleLayout);
        clearErrorWhenEdited(binding.lostDescriptionInput, binding.lostDescriptionLayout);
        clearErrorWhenEdited(binding.lostLocationInput, binding.lostLocationLayout);

        showChoices();
        listenToDatePicker();
        model.status().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void submit() {
        String title = text(binding.lostTitleInput);
        String description = text(binding.lostDescriptionInput);
        String location = text(binding.lostLocationInput);
        LostFormValidator.Result result = LostFormValidator.validate(
                title, description, model.categoryKey(), location, model.eventDate(), LocalDate.now());

        binding.lostTitleLayout.setError(message(result.title, LostFormValidator.TITLE_MAX, R.string.lost_error_required));
        binding.lostDescriptionLayout.setError(message(result.description, LostFormValidator.DESCRIPTION_MAX, R.string.lost_error_required));
        binding.lostCategoryLayout.setError(message(result.category, 0, R.string.lost_error_category));
        binding.lostLocationLayout.setError(message(result.location, LostFormValidator.LOCATION_MAX, R.string.lost_error_required));
        binding.lostDateLayout.setError(message(result.eventDate, 0, R.string.lost_error_required));
        if (!result.isValid()) return;

        model.post(new ItemDraft("lost", title, description, model.categoryKey(), location, model.eventDate()));
    }

    private void render(LostFormViewModel.Status status) {
        boolean busy = status == LostFormViewModel.Status.WORKING;
        binding.lostSave.setEnabled(!busy);
        binding.lostProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.lostTitleInput.setEnabled(!busy);
        binding.lostDescriptionInput.setEnabled(!busy);
        binding.lostCategoryLayout.setEnabled(!busy);
        binding.lostLocationInput.setEnabled(!busy);
        binding.lostDateInput.setEnabled(!busy);

        if (busy) {
            binding.lostFormStatus.setText(R.string.lost_posting);
        } else if (status == LostFormViewModel.Status.SUCCESS) {
            binding.lostFormStatus.setText(null);
            Snackbar.make(binding.getRoot(), R.string.lost_posted, Snackbar.LENGTH_LONG)
                    .setAnchorView(requireActivity().findViewById(R.id.navigation)) // above the bottom tabs
                    .show();
            binding.lostTitleInput.setText(null);
            binding.lostDescriptionInput.setText(null);
            binding.lostLocationInput.setText(null);
            model.finishSuccess(); // clears category and date, then renders IDLE
            showChoices();
        } else if (status == LostFormViewModel.Status.ERROR) {
            binding.lostFormStatus.setText(R.string.lost_post_failed); // the typed text stays for a retry
        } else {
            binding.lostFormStatus.setText(null);
        }
    }

    /** Shows the category and date kept in the ViewModel. */
    private void showChoices() {
        binding.lostCategoryInput.setText(ReportLabels.category(model.categoryKey()), false);
        String date = model.eventDate();
        binding.lostDateInput.setText(date.isEmpty() ? "" : LostDates.display(date, getResources().getConfiguration().getLocales().get(0)));
    }

    private void openDatePicker() {
        if (getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG) != null) return;
        long today = MaterialDatePicker.todayInUtcMilliseconds();
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setEnd(today)
                .setValidator(DateValidatorPointBackward.before(today))
                .build();
        MaterialDatePicker.Builder<Long> builder = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.lost_date_picker_title)
                .setCalendarConstraints(constraints)
                .setSelection(model.eventDate().isEmpty() ? today : LostDates.toPickerSelection(model.eventDate()));
        MaterialDatePicker<Long> picker = builder.build();
        listenTo(picker);
        picker.show(getChildFragmentManager(), DATE_PICKER_TAG);
    }

    /** After rotation the open picker is recreated without our listener, so attach it again. */
    @SuppressWarnings("unchecked")
    private void listenToDatePicker() {
        Fragment fragment = getChildFragmentManager().findFragmentByTag(DATE_PICKER_TAG);
        if (fragment instanceof MaterialDatePicker) listenTo((MaterialDatePicker<Long>) fragment);
    }

    private void listenTo(MaterialDatePicker<Long> picker) {
        picker.clearOnPositiveButtonClickListeners();
        picker.addOnPositiveButtonClickListener(selection -> {
            if (binding == null || selection == null) return;
            model.setEventDate(LostDates.fromPickerSelection(selection));
            binding.lostDateLayout.setError(null);
            showChoices();
        });
    }

    @Nullable
    private CharSequence message(@Nullable LostFormValidator.Error error, int max, int requiredMessage) {
        if (error == null) return null;
        switch (error) {
            case TOO_LONG: return getString(R.string.lost_error_too_long, max);
            case INVALID_DATE: return getString(R.string.lost_error_invalid_date);
            case FUTURE_DATE: return getString(R.string.lost_error_future_date);
            default: return getString(requiredMessage);
        }
    }

    /** One label per key in Categories.KEYS, in the same order, so a list position maps back to its key. */
    private static String[] categoryLabels() {
        String[] labels = new String[Categories.KEYS.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = ReportLabels.category(Categories.KEYS.get(i));
        return labels;
    }

    private static String text(EditText input) {
        Editable value = input.getText();
        return value == null ? "" : value.toString();
    }

    private static void clearErrorWhenEdited(EditText input, TextInputLayout layout) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) { layout.setError(null); }
            @Override public void afterTextChanged(Editable text) { }
        });
    }
}
