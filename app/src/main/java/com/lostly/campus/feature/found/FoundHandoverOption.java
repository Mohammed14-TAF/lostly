package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.lostly.campus.R;
import com.lostly.campus.data.ReportOptions;
import com.lostly.campus.databinding.FragmentFoundHandoverBinding;
import com.lostly.campus.ui.PlacePicker;
import java.util.Locale;

/**
 * The form's "How can the owner get it back?" choice: "I'm keeping it" (default, shows the email and WhatsApp options) or
 * "I left it at a drop-off point" (shows a place picker and an optional note). The choice lives in FoundViewModel.
 */
final class FoundHandoverOption {
    private static final String STATE_CHOICE = "found_dropoff_choice";
    private static final String STATE_TYPED = "found_dropoff_typed";

    private final FragmentFoundHandoverBinding binding;
    private final FoundViewModel viewModel;
    private final PlacePicker place;

    FoundHandoverOption(FragmentFoundHandoverBinding binding, FoundViewModel viewModel, Locale locale,
                        @Nullable Bundle state) {
        this.binding = binding;
        this.viewModel = viewModel;
        // Its views share IDs with the location picker, so this one keeps its state itself (see saveState).
        binding.dropoffPlace.getRoot().setSaveFromParentEnabled(false);
        if (state != null && viewModel.dropoffChoice.isEmpty()) {
            viewModel.dropoffChoice = state.getString(STATE_CHOICE, "");
        }
        place = new PlacePicker(binding.dropoffPlace, R.string.found_field_dropoff_place, locale,
                viewModel.dropoffChoice, choice -> viewModel.dropoffChoice = choice);
        if (state != null) binding.dropoffPlace.customPlaceInput.setText(state.getString(STATE_TYPED));
        // After Android closed the app, the radio buttons restore themselves and this listener updates the ViewModel.
        binding.handoverGroup.check(viewModel.dropoff ? R.id.handover_dropoff : R.id.handover_keep);
        binding.handoverGroup.setOnCheckedChangeListener((group, checked) -> {
            viewModel.dropoff = checked == R.id.handover_dropoff;
            showChoice();
        });
        showChoice();
    }

    void saveState(@NonNull Bundle outState) {
        outState.putString(STATE_CHOICE, viewModel.dropoffChoice);
        outState.putString(STATE_TYPED, text(binding.dropoffPlace.customPlaceInput.getText()));
    }

    /** Shows the first problem (WhatsApp number, or drop-off fields) on its field; true when the report may be sent. */
    boolean check() {
        if (!viewModel.dropoff) return checkWhatsapp();
        switch (FoundForm.checkDropoff(place.location(), note())) {
            case PLACE_MISSING:
            case PLACE_TOO_LONG:
                place.setError(binding.getRoot().getContext().getString(R.string.found_error_location));
                place.requestFocus();
                return false;
            case NOTE_TOO_LONG:
                binding.dropoffNoteLayout.setError(
                        binding.getRoot().getContext().getString(R.string.found_error_dropoff_note));
                binding.dropoffNoteLayout.requestFocus();
                return false;
            default: return true;
        }
    }

    private boolean checkWhatsapp() {
        if (!FoundForm.isWhatsappInvalid(whatsapp())) return true;
        binding.whatsappLayout.setError(binding.getRoot().getContext().getString(R.string.found_error_whatsapp));
        binding.whatsappLayout.requestFocus();
        return false;
    }

    /** The report's options; email and WhatsApp sharing only apply while the finder keeps the item. */
    ReportOptions options(String question, String answer) {
        if (!viewModel.dropoff) {
            return new ReportOptions(viewModel.shareEmail, FoundForm.whatsapp(whatsapp()), question, answer,
                    ReportOptions.KEEP, null, null);
        }
        return new ReportOptions(false, null, question, answer, ReportOptions.DROPOFF, place.location(), note());
    }

    void clearErrors() {
        place.setError(null);
        binding.dropoffNoteLayout.setError(null);
        binding.whatsappLayout.setError(null);
    }

    void setEnabled(boolean enabled) {
        binding.handoverKeep.setEnabled(enabled);
        binding.handoverDropoff.setEnabled(enabled);
        place.setEnabled(enabled);
        binding.dropoffNoteInput.setEnabled(enabled);
        binding.whatsappInput.setEnabled(enabled);
    }

    /** Back to "I'm keeping it" with empty drop-off fields, after a report is posted. */
    void reset() {
        binding.handoverGroup.check(R.id.handover_keep);
        place.reset();
        binding.dropoffNoteInput.setText(null);
        binding.whatsappInput.setText(null);
    }

    private void showChoice() {
        binding.dropoffGroup.setVisibility(viewModel.dropoff ? View.VISIBLE : View.GONE);
        binding.keepContactGroup.setVisibility(viewModel.dropoff ? View.GONE : View.VISIBLE);
    }

    private String whatsapp() {
        return text(binding.whatsappInput.getText());
    }

    private String note() {
        return text(binding.dropoffNoteInput.getText());
    }

    private static String text(@Nullable Editable value) {
        return value == null ? "" : value.toString();
    }
}
