package com.lostly.campus.feature.found;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundDetailsBinding;
import com.lostly.campus.ui.OptionalText;
import java.util.function.Supplier;

/** The details sheet's contact part: email the finder, or share / stop sharing my own email. */
final class FoundContactPart {
    private final Fragment fragment;
    private final FragmentFoundDetailsBinding binding;
    private final FoundContactViewModel contact;
    private final FoundList.Report report;
    /** Asked each time, as the sheet did, so a sign-out while it is open is seen. */
    private final Supplier<String> myUid;
    /** Drop-off and returned reports show no contact part; see FoundDetails.showsContact. */
    private boolean shown;

    FoundContactPart(Fragment fragment, FragmentFoundDetailsBinding binding, FoundContactViewModel contact,
                     FoundList.Report report, Supplier<String> myUid, boolean shown) {
        this.fragment = fragment;
        this.binding = binding;
        this.contact = contact;
        this.report = report;
        this.myUid = myUid;
        this.shown = shown;
    }

    /** The report was just marked returned: its contact details are gone, so hide them all. */
    void hide() {
        shown = false;
        show();
    }

    /** Shows the contact state for the email the ViewModel holds now, or nothing when hidden. */
    void show() {
        if (!shown) {
            showParts("", "", 0);
            binding.contactProgress.setVisibility(View.GONE);
            OptionalText.show(binding.contactError, "");
            return;
        }
        String email = FoundDetails.clean(contact.contactEmail());
        FoundDetails.Contact state = FoundDetails.contact(report.ownerId, email, myUid.get());
        String own = fragment.getString(R.string.found_contact_own);
        switch (state) {
            case CONTACT: showParts("", email, R.string.found_contact_by_email); break;
            case NONE: showParts(fragment.getString(R.string.found_contact_none), "", 0); break;
            case OWN_SHARED: showParts(own, "", R.string.found_contact_stop_sharing); break;
            default: showParts(own, "", R.string.found_contact_share); break;
        }
        binding.contactButton.setOnClickListener(v -> onButton(state, email));
        showSharingState();
    }

    /** Empty texts are hidden; a {@code button} of 0 hides the button. */
    private void showParts(String message, String email, @StringRes int button) {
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
                    ? contact.failureMessage() : fragment.getString(R.string.found_contact_failed);
        }
        OptionalText.show(binding.contactError, error);
    }

    private void onButton(FoundDetails.Contact state, String email) {
        if (state == FoundDetails.Contact.CONTACT) openEmail(email);
        else if (report.id != null) contact.setShared(report.id, state == FoundDetails.Contact.OWN_NOT_SHARED);
    }

    /** Opens an email app addressed to the finder; the address stays on screen if there is none. */
    private void openEmail(String email) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))
                .putExtra(Intent.EXTRA_EMAIL, new String[] {email})
                .putExtra(Intent.EXTRA_SUBJECT, FoundDetails.mailSubject(report.title));
        try {
            fragment.startActivity(intent);
        } catch (ActivityNotFoundException noEmailApp) {
            OptionalText.show(binding.contactError, fragment.getString(R.string.found_contact_no_email_app));
        }
    }
}
