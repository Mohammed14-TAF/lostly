package com.lostly.campus.feature.found;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundDetailsBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.claims.ClaimsSection;
import com.lostly.campus.feature.saved.SaveReportButton;
import com.lostly.campus.ui.BottomSheets;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.OptionalText;
import java.util.Locale;

/**
 * Details of one found item, opened by tapping a Browse row, with its contact part. The fields come in
 * the arguments (no second Firestore read), so the sheet also comes back after rotation. Back or swiping down closes it.
 */
public class FoundDetailsSheet extends BottomSheetDialogFragment {
    static final String TAG = "found_details";

    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_DESCRIPTION = "description";
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_LOCATION = "location";
    private static final String ARG_EVENT_DATE = "eventDate";
    private static final String ARG_STATUS = "status";
    private static final String ARG_OWNER_ID = "ownerId";
    private static final String ARG_CONTACT_EMAIL = "contactEmail";
    /** The contact email as last shown, which may differ from the arguments after Share / Stop sharing. */
    private static final String STATE_CONTACT_EMAIL = "currentContactEmail";
    private static final String STATE_CLAIMING = "claiming";

    private FragmentFoundDetailsBinding binding;
    private FoundContactViewModel contact;
    /** Present when signed in; it owns the claim listeners. */
    @Nullable private ClaimsSection claims;

    public static FoundDetailsSheet newInstance(FoundList.Report report) {
        Bundle args = new Bundle();
        args.putString(ARG_ID, report.id);
        args.putString(ARG_TITLE, report.title);
        args.putString(ARG_DESCRIPTION, report.description);
        args.putString(ARG_CATEGORY, report.category);
        args.putString(ARG_LOCATION, report.location);
        args.putString(ARG_EVENT_DATE, report.eventDate);
        args.putString(ARG_STATUS, report.status);
        args.putString(ARG_OWNER_ID, report.ownerId);
        args.putString(ARG_CONTACT_EMAIL, report.contactEmail);
        FoundDetailsSheet sheet = new FoundDetailsSheet();
        sheet.setArguments(args);
        return sheet;
    }

    /**
     * Opens the sheet unless one is already open. showNow adds it at once, so a fast second tap
     * already finds it and is ignored.
     */
    static void show(FragmentManager manager, FoundList.Report report) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        newInstance(report).showNow(manager, TAG);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_found_details, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheets.openFully(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentFoundDetailsBinding.bind(view);
        FoundList.Report report = reportFromArguments();
        FoundDetails details = FoundDetails.of(report, Locale.getDefault());
        binding.detailsIcon.setImageResource(CategoryUi.icon(report.category));
        OptionalText.show(binding.detailsTitle, details.title);
        binding.detailsReturned.setVisibility(details.returned ? View.VISIBLE : View.GONE);
        OptionalText.show(binding.detailsCategory, details.category);
        OptionalText.show(binding.detailsLocation, details.location);
        OptionalText.show(binding.detailsDate,
                details.date.isEmpty() ? "" : getString(R.string.found_details_date, details.date));
        OptionalText.show(binding.detailsDescription, details.description);

        SaveReportButton.attach(this, binding.saveButton, requireArguments().getString(ARG_ID));

        contact = new ViewModelProvider(this).get(FoundContactViewModel.class);
        contact.start(state != null && state.containsKey(STATE_CONTACT_EMAIL)
                ? state.getString(STATE_CONTACT_EMAIL) : requireArguments().getString(ARG_CONTACT_EMAIL));
        contact.status().observe(getViewLifecycleOwner(), status -> showContact());

        String itemId = requireArguments().getString(ARG_ID);
        String uid = myUid();
        if (itemId != null && uid != null) {
            claims = new ClaimsSection(binding.claims, itemId, uid, state != null && state.getBoolean(STATE_CLAIMING),
                    () -> contact.setShared(itemId, true),
                    () -> {
                        if (binding != null) binding.detailsReturned.setVisibility(View.VISIBLE);
                    });
            claims.start();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (contact != null) outState.putString(STATE_CONTACT_EMAIL, contact.contactEmail());
        if (claims != null) outState.putBoolean(STATE_CLAIMING, claims.isClaiming());
    }

    @Override
    public void onDestroyView() {
        if (claims != null) claims.stop();
        claims = null;
        binding = null;
        super.onDestroyView();
    }

    private FoundList.Report reportFromArguments() {
        Bundle args = requireArguments();
        return new FoundList.Report(
                args.getString(ARG_ID),
                "found",
                args.getString(ARG_TITLE),
                args.getString(ARG_DESCRIPTION),
                args.getString(ARG_CATEGORY),
                args.getString(ARG_LOCATION),
                args.getString(ARG_EVENT_DATE),
                args.getString(ARG_STATUS),
                args.getString(ARG_OWNER_ID),
                args.getString(ARG_CONTACT_EMAIL));
    }

    // ---- Contact: email the finder, or share / stop sharing my own email ----

    private void showContact() {
        String email = FoundDetails.clean(contact.contactEmail());
        FoundDetails.Contact state = FoundDetails.contact(
                requireArguments().getString(ARG_OWNER_ID), email, myUid());
        String own = getString(R.string.found_contact_own);
        switch (state) {
            case CONTACT: showContactParts("", email, R.string.found_contact_by_email); break;
            case NONE: showContactParts(getString(R.string.found_contact_none), "", 0); break;
            case OWN_SHARED: showContactParts(own, "", R.string.found_contact_stop_sharing); break;
            default: showContactParts(own, "", R.string.found_contact_share); break;
        }
        binding.contactButton.setOnClickListener(v -> onContactButton(state, email));
        showSharingState();
    }

    /** Empty texts are hidden; a {@code button} of 0 hides the button. */
    private void showContactParts(String message, String email, @StringRes int button) {
        OptionalText.show(binding.contactMessage, message);
        OptionalText.show(binding.contactEmail, email);
        binding.contactButton.setVisibility(button == 0 ? View.GONE : View.VISIBLE);
        if (button != 0) binding.contactButton.setText(button);
    }

    /** Progress and a disabled button while Share / Stop sharing runs, then its error if it failed. */
    private void showSharingState() {
        boolean saving = contact.isSaving();
        binding.contactButton.setEnabled(!saving);
        binding.contactProgress.setVisibility(saving ? View.VISIBLE : View.GONE);
        String error = "";
        if (contact.status().getValue() == FoundContactViewModel.Status.FAILED) {
            error = contact.failureMessage() != null
                    ? contact.failureMessage() : getString(R.string.found_contact_failed);
        }
        OptionalText.show(binding.contactError, error);
    }

    private void onContactButton(FoundDetails.Contact state, String email) {
        String reportId = requireArguments().getString(ARG_ID);
        if (state == FoundDetails.Contact.CONTACT) openEmail(email);
        else if (reportId != null) contact.setShared(reportId, state == FoundDetails.Contact.OWN_NOT_SHARED);
    }

    /** Opens an email app addressed to the finder; the address stays on screen if there is none. */
    private void openEmail(String email) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))
                .putExtra(Intent.EXTRA_EMAIL, new String[] {email})
                .putExtra(Intent.EXTRA_SUBJECT, FoundDetails.mailSubject(requireArguments().getString(ARG_TITLE)));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException noEmailApp) {
            OptionalText.show(binding.contactError, getString(R.string.found_contact_no_email_app));
        }
    }

    @Nullable
    private String myUid() {
        FirebaseUser user = Session.currentUser(requireContext());
        return user == null ? null : user.getUid();
    }
}
