package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.textfield.TextInputLayout;
import com.lostly.campus.R;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.databinding.FragmentFoundFormBinding;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.PlacePicker;
import java.time.LocalDate;
import java.util.Locale;

/** "Report found item": the form with category, place, date, secret question, email opt-in, submit and error messages. */
public class FoundFormFragment extends Fragment {
    private static final String STATE_PLACE = "found_place_choice";

    private FragmentFoundFormBinding binding;
    private FoundViewModel viewModel;
    private FoundShareEmailOption shareEmail;
    private FoundDateField date;
    private FoundSecretQuestion secret;
    private FoundHandoverOption handover;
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
        date = new FoundDateField(this, binding, viewModel);
        secret = new FoundSecretQuestion(binding);
        handover = new FoundHandoverOption(binding.handover, viewModel,
                getResources().getConfiguration().getLocales().get(0), state);
        shareEmail = new FoundShareEmailOption(this, binding.handover, viewModel);
        binding.submit.setOnClickListener(v -> submit());
        viewModel.status().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (viewModel != null) outState.putString(STATE_PLACE, viewModel.placeChoice);
        if (handover != null) handover.saveState(outState);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        place = null;
        date = null;
        secret = null;
        handover = null;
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
        if (!secret.check() || !handover.check()) return;
        viewModel.submit(draft, handover.options(secret.question(), secret.answer()));
    }

    private static String text(@Nullable Editable value) {
        return value == null ? "" : value.toString();
    }

    private void clearErrors() {
        for (TextInputLayout layout : new TextInputLayout[] {binding.titleLayout, binding.descriptionLayout,
                binding.categoryLayout, binding.dateLayout}) {
            layout.setError(null);
        }
        secret.clearErrors();
        handover.clearErrors();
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
        handover.setEnabled(!saving);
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
        secret.reset();
        handover.reset();
        binding.categoryInput.setText(null, false);
        shareEmail.reset();
        date.show();
        binding.titleInput.clearFocus();
    }
}
