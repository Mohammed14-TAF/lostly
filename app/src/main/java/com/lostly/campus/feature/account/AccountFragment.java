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
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.FirebaseProvider;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.data.local.MatchDao;
import com.lostly.campus.data.local.ReportMatch;
import com.lostly.campus.databinding.FragmentAccountBinding;
import com.lostly.campus.databinding.ItemHomeReportBinding;
import com.lostly.campus.feature.admin.AdminUsersButton;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.home.Tabs;
import com.lostly.campus.feature.matches.MatchAlerts;
import com.lostly.campus.feature.matches.MatchPermission;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.StateMessage;
import java.util.List;
import java.util.Locale;

/** Sign in, create an account, reset a password, and see your own profile and reports. */
public class AccountFragment extends Fragment {
    private FragmentAccountBinding binding;
    private AccountViewModel model;
    private ListenerRegistration myReportsListener;
    private String myReportsOwner;
    private LiveData<List<ReportMatch>> matches;
    private String matchesOwner;
    private final MatchPermission matchAlerts = new MatchPermission(this, this::showAlertsButton);

    public AccountFragment() { super(R.layout.fragment_account); }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentAccountBinding.bind(view);
        setUpSettings();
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
        binding.matchesAlertsButton.setOnClickListener(v -> matchAlerts.turnOn());
        binding.email.addTextChangedListener(clearErrorWhenEdited(binding.emailLayout));
        binding.password.addTextChangedListener(clearErrorWhenEdited(binding.passwordLayout));
    }

    @Override
    public void onResume() {
        super.onResume();
        // The student may be coming back from the phone's notification settings.
        MatchAlerts.checkLocal(requireContext());
        showAlertsButton();
    }

    /** "Notify me about matches", only while notifications are off. */
    private void showAlertsButton() {
        if (binding == null) return;
        binding.matchesAlertsButton.setVisibility(MatchAlerts.enabled(requireContext()) ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        stopMyReports();
        stopMatches();
        binding = null;
        super.onDestroyView();
    }

    /** Theme switch and language button. They work without Firebase and without signing in. */
    private void setUpSettings() {
        AppSettings.Theme theme = AppSettings.theme(requireContext());
        binding.themeGroup.check(theme == AppSettings.Theme.LIGHT ? R.id.theme_light
                : theme == AppSettings.Theme.DARK ? R.id.theme_dark : R.id.theme_system);
        binding.themeGroup.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            AppSettings.setTheme(requireContext(), id == R.id.theme_light ? AppSettings.Theme.LIGHT
                    : id == R.id.theme_dark ? AppSettings.Theme.DARK : AppSettings.Theme.SYSTEM);
        });
        String[] names = languageNames();
        int current = AppSettings.indexOfLanguage(AppSettings.language());
        binding.languageButton.setText(getString(R.string.settings_language_button, names[current]));
        binding.languageButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_language)
                .setSingleChoiceItems(names, current, (dialog, which) -> {
                    dialog.dismiss();
                    // The app redraws in the new language by itself.
                    if (which != current) AppSettings.setLanguage(AppSettings.LANGUAGES[which]);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show());
    }

    /** Same order as AppSettings.LANGUAGES. Each language is written in itself, so anyone can find theirs. */
    private String[] languageNames() {
        return new String[] {
                getString(R.string.settings_language_system),
                getString(R.string.settings_language_en),
                getString(R.string.settings_language_ar),
                getString(R.string.settings_language_tr)
        };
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
        AdminUsersButton.attach(this, binding.adminUsersButton);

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
            startMatches(user.getUid());
        } else {
            stopMyReports();
            stopMatches();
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
        showMyReportsMessage(StateMessage.Kind.LOADING, R.string.account_my_reports_loading);
        myReportsListener = MyReports.query(uid).addSnapshotListener((snapshot, error) -> {
            if (binding == null) return;
            if (error != null || snapshot == null) showMyReportsMessage(StateMessage.Kind.ERROR, R.string.account_my_reports_error);
            else showMyReports(MyReports.newestFirst(snapshot.getDocuments()));
        });
    }

    private void stopMyReports() {
        if (myReportsListener != null) myReportsListener.remove();
        myReportsListener = null;
        myReportsOwner = null;
        if (binding != null) {
            binding.myReportsList.removeAllViews();
            binding.returnedBadge.setVisibility(View.GONE);
        }
    }

    private void showMyReportsMessage(StateMessage.Kind kind, @StringRes int message) {
        binding.returnedBadge.setVisibility(View.GONE);
        binding.myReportsList.removeAllViews();
        StateMessage.show(binding.myReportsMessage, kind, message);
    }

    private void showMyReports(List<DocumentSnapshot> reports) {
        if (reports.isEmpty()) {
            showMyReportsMessage(StateMessage.Kind.EMPTY, R.string.account_my_reports_empty);
            return;
        }
        binding.myReportsMessage.setVisibility(View.GONE);
        binding.myReportsList.removeAllViews();
        ReturnedBadge.show(binding.returnedBadge, reports);
        Locale locale = Locale.getDefault();
        for (DocumentSnapshot report : reports) {
            boolean lost = "lost".equals(report.getString("type"));
            boolean returned = "returned".equals(report.getString("status"));
            String category = report.getString("category");
            ItemHomeReportBinding row = ItemHomeReportBinding.inflate(getLayoutInflater(), binding.myReportsList, false);
            row.reportIcon.setImageResource(CategoryUi.icon(category));
            row.reportTitle.setText(report.getString("title"));
            row.reportDetails.setText(ReportLabels.join(
                    getString(lost ? R.string.lost : R.string.found),
                    CategoryUi.label(category, locale),
                    getString(returned ? R.string.report_status_returned : R.string.report_status_open),
                    ReportLabels.date(report.getString("eventDate"), locale)));
            row.getRoot().setOnClickListener(v -> Tabs.open(this, lost ? R.id.nav_lost : R.id.nav_found));
            binding.myReportsList.addView(row.getRoot());
        }
    }

    /**
     * Possible matches from the local database (MatchDao, a SELF JOIN on reports). ReportSync keeps the
     * table filled, and Room re-runs the query by itself whenever reports change.
     */
    private void startMatches(String uid) {
        if (matches != null && uid.equals(matchesOwner)) return;
        stopMatches();
        matchesOwner = uid;
        matches = LostlyDatabase.get(requireContext()).matches().forOwner(uid, MatchDao.DEFAULT_DAYS, MatchDao.LIMIT);
        matches.observe(getViewLifecycleOwner(), this::showMatches);
    }

    private void stopMatches() {
        if (matches != null) matches.removeObservers(getViewLifecycleOwner());
        matches = null;
        matchesOwner = null;
        if (binding != null) binding.matchesList.removeAllViews();
    }

    private void showMatches(List<ReportMatch> found) {
        if (binding == null) return;
        binding.matchesList.removeAllViews();
        if (found == null || found.isEmpty()) {
            StateMessage.show(binding.matchesMessage, StateMessage.Kind.EMPTY,
                    getString(R.string.account_matches_empty, MatchDao.DEFAULT_DAYS));
            return;
        }
        binding.matchesMessage.setVisibility(View.GONE);
        Locale locale = Locale.getDefault();
        for (ReportMatch match : found) {
            ItemHomeReportBinding row = ItemHomeReportBinding.inflate(getLayoutInflater(), binding.matchesList, false);
            row.reportIcon.setImageResource(CategoryUi.icon(match.categoryKey));
            row.reportTitle.setText(getString(R.string.account_matches_found, match.foundTitle));
            row.reportDetails.setText(ReportLabels.join(
                    getString(R.string.account_matches_for, match.lostTitle),
                    CategoryUi.label(match.categoryKey, locale),
                    CampusPlaces.label(match.foundLocation, locale),
                    ReportLabels.date(match.foundDate, locale)));
            row.getRoot().setOnClickListener(v -> Tabs.open(this, R.id.nav_found));
            binding.matchesList.addView(row.getRoot());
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
