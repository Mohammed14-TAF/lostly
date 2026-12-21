package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;
import com.lostly.campus.R;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.databinding.FragmentFoundFormBinding;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.PlacePicker;
import java.time.LocalDate;
import java.util.Locale;

/** "Report found item": the form with category, date picker, email opt-in, submit and error messages. */
public class FoundFormFragment extends Fragment {
    private static final String DATE_PICKER_TAG = "found_date_picker";
    private static final String STATE_PLACE = "found_place_choice";

    private FragmentFoundFormBinding binding;
    private FoundViewModel viewModel;
    private FoundShareEmailOption shareEmail;
    private PlacePicker place;

    public FoundFormFragment() { super(R.layout.fragment_found_form); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentFoundFormBinding.bind(view);
        viewModel = new ViewModelProvider(requireParentFragment()).get(FoundViewModel.class);

        setUpCategory();
        // The ViewModel is empty when Android closed the app in the background; the typed place comes back by itself.
        if (state != null && viewModel.placeChoice.isEmpty()) viewModel.placeChoice = state.getString(STATE_PLACE, "");
        place = new PlacePicker(binding.foundPlace, R.string.found_field_location,
                getResources().getConfiguration().getLocales().get(0),
                viewModel.placeChoice, choice -> viewModel.placeChoice = choice);
        setUpDate();
        shareEmail = new FoundShareEmailOption(this, binding, viewModel);
        binding.submit.setOnClickListener(v -> submit());
        viewModel.status().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (viewModel != null) outState.putString(STATE_PLACE, viewModel.placeChoice);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        place = null;
        super.onDestroyView();
    }

    // ---- Category: a fixed list of agreed keys, shown as readable labels ----

    private void setUpCategory() {
        // CategoryUi.labels follows Categories.KEYS, which is FoundForm.CATEGORIES, so position i is key i.
        binding.categoryInput.setAdapter(new FoundCategoryAdapter(requireContext(), CategoryUi.labels(Locale.getDefault())));
        binding.categoryInput.setOnItemClickListener((parent, item, position, id) -> {
            viewModel.categoryKey = FoundForm.CATEGORIES.get(position);
            binding.categoryLayout.setError(null);
        });
        // Restore the picked category after rotation without opening the list.
        binding.categoryInput.setText(CategoryUi.label(viewModel.categoryKey, Locale.getDefault()), false);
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
                place.location(),
                viewModel.eventDate);
        try {
            FoundForm.validate(draft, LocalDate.now());
        } catch (IllegalArgumentException invalid) {
            showError(invalid);
            return;
        }
        String question = text(binding.secretQuestionInput.getText());
        String answer = text(binding.secretAnswerInput.getText());
        switch (FoundForm.checkSecret(question, answer)) {
            case QUESTION_MISSING: markField(binding.secretQuestionLayout, R.string.claim_error_question); return;
            case ANSWER_MISSING: markField(binding.secretAnswerLayout, R.string.claim_error_answer); return;
            case TOO_LONG: binding.status.setText(R.string.found_error_other); return;
            default: break;
        }
        viewModel.submit(draft, question, answer);
    }

    private static String text(@Nullable Editable value) {
        return value == null ? "" : value.toString();
    }

    private void clearErrors() {
        for (TextInputLayout layout : new TextInputLayout[] {binding.titleLayout, binding.descriptionLayout,
                binding.categoryLayout, binding.dateLayout,
                binding.secretQuestionLayout, binding.secretAnswerLayout}) {
            layout.setError(null);
        }
        place.setError(null);
        binding.status.setText(null);
    }

    private void showError(IllegalArgumentException invalid) {
        switch (FoundForm.fieldFor(invalid)) {
            case TITLE: markField(binding.titleLayout, R.string.found_error_title); break;
            case DESCRIPTION: markField(binding.descriptionLayout, R.string.found_error_description); break;
            case CATEGORY: markField(binding.categoryLayout, R.string.found_error_category); break;
            case LOCATION:
                place.setError(getString(R.string.found_error_location));
                place.requestFocus();
                break;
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

    // ---- Saving state ----

    private void render(FoundViewModel.Status status) {
        boolean saving = status == FoundViewModel.Status.SAVING;
        binding.progress.setVisibility(saving ? View.VISIBLE : View.GONE);
        binding.submit.setEnabled(!saving);
        place.setEnabled(!saving);
        switch (status) {
            case SAVING: binding.status.setText(R.string.found_saving); break;
            case SAVED: showSaved(); break;
            case FAILED: binding.status.setText(viewModel.failureMessage() != null
                    ? viewModel.failureMessage() : getString(R.string.found_failed)); break;
            case SIGNED_OUT: binding.status.setText(R.string.found_signed_out); break;
            default: break;
        }
    }

    /** The "Thanks!" message is shown by FoundBrowseFragment, so the form only clears and hands over. */
    private void showSaved() {
        binding.status.setText(null);
        if (!viewModel.takeClearForm()) return;
        clearForm();
        viewModel.setBrowsing(true);
    }

    private void clearForm() {
        binding.titleInput.setText(null);
        binding.descriptionInput.setText(null);
        place.reset();
        binding.secretQuestionInput.setText(null);
        binding.secretAnswerInput.setText(null);
        binding.categoryInput.setText(null, false);
        shareEmail.reset();
        showDate();
        binding.titleInput.clearFocus();
    }
}
