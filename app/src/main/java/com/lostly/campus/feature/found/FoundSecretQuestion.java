package com.lostly.campus.feature.found;

import android.text.Editable;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.google.android.material.textfield.TextInputLayout;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundFormBinding;

/** The form's optional secret question and answer: reads, checks and clears them. The fields keep their own text on rotation. */
final class FoundSecretQuestion {
    private final FragmentFoundFormBinding binding;

    FoundSecretQuestion(FragmentFoundFormBinding binding) {
        this.binding = binding;
    }

    String question() { return text(binding.secretQuestionInput.getText()); }

    String answer() { return text(binding.secretAnswerInput.getText()); }

    /** Shows the first problem on its field (or in the status line); true when both may be sent. */
    boolean check() {
        switch (FoundForm.checkSecret(question(), answer())) {
            case QUESTION_MISSING: return mark(binding.secretQuestionLayout, R.string.claim_error_question);
            case ANSWER_MISSING: return mark(binding.secretAnswerLayout, R.string.claim_error_answer);
            case TOO_LONG:
                binding.status.setText(R.string.found_error_other);
                return false;
            default: return true;
        }
    }

    void clearErrors() {
        binding.secretQuestionLayout.setError(null);
        binding.secretAnswerLayout.setError(null);
    }

    void reset() {
        binding.secretQuestionInput.setText(null);
        binding.secretAnswerInput.setText(null);
    }

    private static boolean mark(TextInputLayout layout, @StringRes int message) {
        layout.setError(layout.getContext().getString(message));
        layout.requestFocus();
        return false;
    }

    private static String text(@Nullable Editable value) {
        return value == null ? "" : value.toString();
    }
}
