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
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.data.Categories;
import com.lostly.campus.data.ItemDraft;
import com.lostly.campus.data.PhoneNumbers;
import com.lostly.campus.data.ReportOptions;
import com.lostly.campus.databinding.FragmentLostFormBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.home.Tabs;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.PlacePicker;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Form for posting a lost report, or for editing one when created with {@link #edit}. Opened on top of
 * LostListFragment (inside LostFragment); after a successful save it sends {@link #RESULT_POSTED} or
 * {@link #RESULT_UPDATED} and closes.
 */
public class LostFormFragment extends Fragment {
    /** Fragment result sent to the Lost list after a report is posted. */
    static final String RESULT_POSTED = "lost_posted";
    /** Fragment result sent to the Lost list after changes to a report are saved. */
    static final String RESULT_UPDATED = "lost_updated";
    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_DESCRIPTION = "description";
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_LOCATION = "location";
    private static final String ARG_DATE = "eventDate";
    private static final String ARG_EMAIL_SHARED = "emailShared";
    private static final String ARG_WHATSAPP = "contactWhatsapp";
    private static final String DATE_PICKER_TAG = "lost_date_picker";

    private FragmentLostFormBinding binding;
    private LostFormViewModel model;
    private PlacePicker place;
    /** The report being edited, or null when posting a new one. */
    @Nullable private String reportId;

    public LostFormFragment() { super(R.layout.fragment_lost_form); }

    /** The form in edit mode, filled with the report's current values. Offer it only to the report's owner. */
    @NonNull
    static LostFormFragment edit(@NonNull LostReport report) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_ID, report.id);
        arguments.putString(ARG_TITLE, report.title);
        arguments.putString(ARG_DESCRIPTION, report.description);
        arguments.putString(ARG_CATEGORY, report.editableCategory());
        arguments.putString(ARG_LOCATION, report.location);
        arguments.putString(ARG_DATE, report.editableDate());
        arguments.putBoolean(ARG_EMAIL_SHARED, !LostContact.clean(report.contactEmail).isEmpty());
        arguments.putString(ARG_WHATSAPP, report.contactWhatsapp);
        LostFormFragment form = new LostFormFragment();
        form.setArguments(arguments);
        return form;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentLostFormBinding.bind(view);
        model = new ViewModelProvider(this).get(LostFormViewModel.class);
        reportId = getArguments() == null ? null : getArguments().getString(ARG_ID);
        if (reportId != null) {
            binding.lostFormTitle.setText(R.string.lost_edit_title);
            binding.lostFormIntro.setText(R.string.lost_edit_intro);
            binding.lostSave.setText(R.string.lost_edit_save);
            // Only the first time: after rotation the fields already hold the user's changes.
            if (state == null) fillIn(requireArguments());
        }

        // The team's shared category list: the key is stored, the label is what the rest of the app shows.
        binding.lostCategoryInput.setSimpleItems(CategoryUi.labels(locale()).toArray(new String[0]));
        binding.lostCategoryInput.setOnItemClickListener((parent, item, position, id) -> {
            model.setCategoryKey(Categories.KEYS.get(position));
            binding.lostCategoryLayout.setError(null);
        });
        place = new PlacePicker(binding.lostPlace, R.string.lost_field_location, locale(),
                model.placeChoice(), model::setPlaceChoice);
        // As above, only the first time.
        if (reportId != null && state == null) place.setLocation(requireArguments().getString(ARG_LOCATION));
        binding.lostDateInput.setOnClickListener(v -> openDatePicker());
        setUpContact();
        binding.lostSave.setOnClickListener(v -> submit());
        clearErrorWhenEdited(binding.lostTitleInput, binding.lostTitleLayout);
        clearErrorWhenEdited(binding.lostDescriptionInput, binding.lostDescriptionLayout);
        clearErrorWhenEdited(binding.lostWhatsappInput, binding.lostWhatsappLayout);

        showChoices();
        listenToDatePicker();
        model.status().observe(getViewLifecycleOwner(), this::render);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        place = null;
    }

    private void fillIn(Bundle report) {
        binding.lostTitleInput.setText(report.getString(ARG_TITLE));
        binding.lostDescriptionInput.setText(report.getString(ARG_DESCRIPTION));
        model.setCategoryKey(report.getString(ARG_CATEGORY, ""));
        model.setEventDate(report.getString(ARG_DATE, ""));
        model.setShareEmail(report.getBoolean(ARG_EMAIL_SHARED));
        binding.lostWhatsappInput.setText(report.getString(ARG_WHATSAPP));
    }

    private void submit() {
        String title = text(binding.lostTitleInput);
        String description = text(binding.lostDescriptionInput);
        String location = place.location();
        LostFormValidator.Result result = LostFormValidator.validate(
                title, description, model.categoryKey(), location, model.eventDate(), LocalDate.now());

        binding.lostTitleLayout.setError(message(result.title, LostFormValidator.TITLE_MAX, R.string.lost_error_required));
        binding.lostDescriptionLayout.setError(message(result.description, LostFormValidator.DESCRIPTION_MAX, R.string.lost_error_required));
        binding.lostCategoryLayout.setError(message(result.category, 0, R.string.lost_error_category));
        place.setError(message(result.location, LostFormValidator.LOCATION_MAX, R.string.lost_error_required));
        binding.lostDateLayout.setError(message(result.eventDate, 0, R.string.lost_error_required));
        if (!result.isValid()) return;

        ItemDraft draft = new ItemDraft("lost", title, description, model.categoryKey(), location, model.eventDate());
        // Optional WhatsApp number: empty is fine, anything else must be a valid number.
        String typedNumber = text(binding.lostWhatsappInput).trim();
        String number = typedNumber.isEmpty() ? null : PhoneNumbers.normalize(typedNumber);
        if (!typedNumber.isEmpty() && number == null) {
            binding.lostWhatsappLayout.setError(getString(R.string.found_error_whatsapp));
            binding.lostWhatsappLayout.requestFocus();
            return;
        }
        boolean share = model.shareEmail() && emailVerified();
        if (reportId == null) {
            model.post(draft, new ReportOptions(share, number, null, null, null, null, null));
        } else {
            boolean sharedBefore = requireArguments().getBoolean(ARG_EMAIL_SHARED);
            model.update(reportId, draft, share == sharedBefore ? null : share, number);
        }
    }

    /**
     * The contact part. When editing it starts with what the report shares now, so the owner can also stop sharing.
     * The email box is disabled until the account email is verified, with a button to the Account tab.
     */
    private void setUpContact() {
        boolean verified = emailVerified();
        if (!verified) model.setShareEmail(false);
        binding.lostShareEmail.setEnabled(verified);
        binding.lostShareEmail.setChecked(model.shareEmail());
        binding.lostShareEmail.setOnCheckedChangeListener((box, checked) -> model.setShareEmail(checked));
        binding.lostShareEmailUnverified.setVisibility(verified ? View.GONE : View.VISIBLE);
        binding.lostOpenAccount.setOnClickListener(v -> Tabs.open(this, R.id.nav_account));
    }

    private boolean emailVerified() {
        FirebaseUser user = Session.currentUser(requireContext());
        return user != null && user.isEmailVerified();
    }

    private void render(LostFormViewModel.Status status) {
        boolean editing = reportId != null;
        boolean busy = status == LostFormViewModel.Status.WORKING;
        binding.lostSave.setEnabled(!busy);
        binding.lostProgress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.lostTitleInput.setEnabled(!busy);
        binding.lostDescriptionInput.setEnabled(!busy);
        binding.lostCategoryLayout.setEnabled(!busy);
        place.setEnabled(!busy);
        binding.lostDateInput.setEnabled(!busy);
        binding.lostShareEmail.setEnabled(!busy && emailVerified());
        binding.lostWhatsappInput.setEnabled(!busy);

        if (busy) {
            binding.lostFormStatus.setText(editing ? R.string.lost_updating : R.string.lost_posting);
        } else if (status == LostFormViewModel.Status.SUCCESS) {
            // Back to IDLE first, so SUCCESS is not handled again (for example after rotation).
            model.finishSuccess();
            // Close the form; the list shows "posted" or "updated", and the saved report.
            getParentFragmentManager().setFragmentResult(editing ? RESULT_UPDATED : RESULT_POSTED, Bundle.EMPTY);
            getParentFragmentManager().popBackStack();
        } else if (status == LostFormViewModel.Status.ERROR) {
            // The typed text stays for a retry.
            binding.lostFormStatus.setText(editing ? R.string.lost_update_failed : R.string.lost_post_failed);
        } else {
            binding.lostFormStatus.setText(null);
        }
    }

    /** Shows the category and date kept in the ViewModel. */
    private void showChoices() {
        binding.lostCategoryInput.setText(CategoryUi.label(model.categoryKey(), locale()), false);
        String date = model.eventDate();
        binding.lostDateInput.setText(date.isEmpty() ? "" : LostDates.display(date, locale()));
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

    /** The app's language, for category names and dates. */
    private Locale locale() {
        return getResources().getConfiguration().getLocales().get(0);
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
