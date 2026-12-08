package com.lostly.campus.feature.account;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lostly.campus.R;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.databinding.FragmentAccountBinding;
import com.lostly.campus.databinding.ItemHomeReportBinding;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.home.Tabs;
import java.util.List;
import java.util.Locale;

/** Sign in, create an account, reset a password, and see your own profile and reports. */
public class AccountFragment extends Fragment {
    private FragmentAccountBinding binding;
    private AccountViewModel model;
    private ListenerRegistration myReportsListener;
    private String myReportsOwner;

    public AccountFragment() { super(R.layout.fragment_account); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentAccountBinding.bind(view);
        if (!FirebaseProvider.isConfigured(requireContext())) {
            binding.signedInGroup.setVisibility(View.GONE);
            binding.signedOutGroup.setVisibility(View.VISIBLE);
            setFormEnabled(false);
            binding.status.setText(R.string.firebase_missing);
            return;
        }
        model = new ViewModelProvider(this).get(AccountViewModel.class);
        Session.user(requireContext()).observe(getViewLifecycleOwner(), user -> render());
        model.status().observe(getViewLifecycleOwner(), status -> render());

        binding.signIn.setOnClickListener(v -> submit(false));
        binding.register.setOnClickListener(v -> submit(true));
        binding.forgotPassword.setOnClickListener(v -> resetPassword());
        binding.signOut.setOnClickListener(v -> model.signOut());
        binding.resendVerification.setOnClickListener(v -> model.resendVerification());
        binding.checkVerification.setOnClickListener(v -> model.refreshVerification());
        binding.email.addTextChangedListener(clearErrorWhenEdited(binding.emailLayout));
        binding.password.addTextChangedListener(clearErrorWhenEdited(binding.passwordLayout));
    }

    @Override
    public void onDestroyView() {
        stopMyReports();
        binding = null;
        super.onDestroyView();
    }

    private void render() {
        if (binding == null) return;
        FirebaseUser user = Session.currentUser(requireContext());
        AccountViewModel.Status status = model.status().getValue();
        boolean busy = status == AccountViewModel.Status.WORKING;

        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.signedOutGroup.setVisibility(user == null ? View.VISIBLE : View.GONE);
        binding.signedInGroup.setVisibility(user == null ? View.GONE : View.VISIBLE);
        setFormEnabled(!busy);
        binding.signOut.setEnabled(!busy);

        if (user != null) {
            binding.password.setText(null);
            binding.profileEmail.setText(getString(R.string.signed_in_as, user.getEmail()));
            boolean verified = user.isEmailVerified();
            binding.verificationStatus.setText(verified ? R.string.account_verified : R.string.account_not_verified);
            binding.resendVerification.setVisibility(verified ? View.GONE : View.VISIBLE);
            binding.checkVerification.setVisibility(verified ? View.GONE : View.VISIBLE);
            binding.resendVerification.setEnabled(!busy);
            binding.checkVerification.setEnabled(!busy);
            startMyReports(user.getUid());
        } else {
            stopMyReports();
        }

        if (busy) {
            binding.status.setText(R.string.auth_working);
        } else if (status == AccountViewModel.Status.ERROR) {
            binding.status.setText(messageFor(model.lastError()));
        } else if (status == AccountViewModel.Status.RESET_SENT && user == null) {
            binding.status.setText(R.string.account_reset_sent);
        } else if (status == AccountViewModel.Status.VERIFICATION_SENT && user != null) {
            binding.status.setText(getString(R.string.account_verification_sent, user.getEmail()));
        } else {
            binding.status.setText(null);
        }
    }

    /** Listens to the signed-in student's own reports; does nothing if already listening for them. */
    private void startMyReports(String uid) {
        if (myReportsListener != null && uid.equals(myReportsOwner)) return;
        stopMyReports();
        myReportsOwner = uid;
        showMyReportsMessage(R.string.account_my_reports_loading);
        myReportsListener = MyReports.query(uid).addSnapshotListener((snapshot, error) -> {
            if (binding == null) return;
            if (error != null || snapshot == null) showMyReportsMessage(R.string.account_my_reports_error);
            else showMyReports(MyReports.newestFirst(snapshot.getDocuments()));
        });
    }

    private void stopMyReports() {
        if (myReportsListener != null) myReportsListener.remove();
        myReportsListener = null;
        myReportsOwner = null;
        if (binding != null) binding.myReportsList.removeAllViews();
    }

    private void showMyReportsMessage(@StringRes int message) {
        binding.myReportsList.removeAllViews();
        binding.myReportsMessage.setText(message);
        binding.myReportsMessage.setVisibility(View.VISIBLE);
    }

    private void showMyReports(List<DocumentSnapshot> reports) {
        if (reports.isEmpty()) {
            showMyReportsMessage(R.string.account_my_reports_empty);
            return;
        }
        binding.myReportsMessage.setVisibility(View.GONE);
        binding.myReportsList.removeAllViews();
        for (DocumentSnapshot report : reports) {
            boolean lost = "lost".equals(report.getString("type"));
            boolean returned = "returned".equals(report.getString("status"));
            ItemHomeReportBinding row = ItemHomeReportBinding.inflate(getLayoutInflater(), binding.myReportsList, false);
            row.reportTitle.setText(report.getString("title"));
            row.reportDetails.setText(ReportLabels.join(
                    getString(lost ? R.string.lost : R.string.found),
                    ReportLabels.category(report.getString("category")),
                    getString(returned ? R.string.report_status_returned : R.string.report_status_open),
                    ReportLabels.date(report.getString("eventDate"), Locale.getDefault())));
            row.getRoot().setOnClickListener(v -> Tabs.open(this, lost ? R.id.nav_lost : R.id.nav_found));
            binding.myReportsList.addView(row.getRoot());
        }
    }

    private void submit(boolean register) {
        String email = text(binding.email).trim();
        String password = text(binding.password);
        // Check both fields so the user sees every problem at once.
        boolean emailOk = showProblem(binding.emailLayout, AuthValidator.checkEmail(email));
        boolean passwordOk = showProblem(binding.passwordLayout, AuthValidator.checkPassword(password));
        if (!emailOk || !passwordOk) return;
        hideKeyboard();
        model.authenticate(email, password, register);
    }

    private void resetPassword() {
        String email = text(binding.email).trim();
        binding.passwordLayout.setError(null);
        if (!showProblem(binding.emailLayout, AuthValidator.checkEmail(email))) return;
        hideKeyboard();
        model.sendPasswordReset(email);
    }

    private void setFormEnabled(boolean enabled) {
        binding.email.setEnabled(enabled);
        binding.password.setEnabled(enabled);
        binding.signIn.setEnabled(enabled);
        binding.register.setEnabled(enabled);
        binding.forgotPassword.setEnabled(enabled);
    }

    private boolean showProblem(TextInputLayout field, AuthValidator.Problem problem) {
        field.setError(problem == AuthValidator.Problem.NONE ? null : getString(messageFor(problem)));
        return problem == AuthValidator.Problem.NONE;
    }

    private void hideKeyboard() {
        InputMethodManager keyboard = requireContext().getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
    }

    @StringRes
    static int messageFor(AuthValidator.Problem problem) {
        switch (problem) {
            case EMAIL_EMPTY: return R.string.error_email_empty;
            case EMAIL_INVALID: return R.string.error_email_invalid;
            case PASSWORD_EMPTY: return R.string.error_password_empty;
            case PASSWORD_TOO_SHORT: return R.string.error_password_short;
            default: return R.string.auth_error_unknown;
        }
    }

    @StringRes
    static int messageFor(AuthError error) {
        switch (error) {
            case INVALID_CREDENTIALS: return R.string.auth_error_invalid_credentials;
            case EMAIL_IN_USE: return R.string.auth_error_email_in_use;
            case WEAK_PASSWORD: return R.string.auth_error_weak_password;
            case INVALID_EMAIL: return R.string.auth_error_invalid_email;
            case ACCOUNT_DISABLED: return R.string.auth_error_disabled;
            case TOO_MANY_REQUESTS: return R.string.auth_error_too_many;
            case NETWORK: return R.string.auth_error_network;
            default: return R.string.auth_error_unknown;
        }
    }

    private static String text(EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private static TextWatcher clearErrorWhenEdited(TextInputLayout field) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { field.setError(null); }
            @Override public void afterTextChanged(Editable s) { }
        };
    }
}
