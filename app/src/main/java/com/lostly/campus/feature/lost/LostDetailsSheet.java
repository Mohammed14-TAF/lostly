package com.lostly.campus.feature.lost;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.databinding.FragmentLostDetailsBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.admin.AdminDeleteButton;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.saved.SaveReportButton;
import com.lostly.campus.feature.share.ShareReportButton;
import com.lostly.campus.ui.BottomSheets;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.OptionalText;
import java.util.Locale;

/**
 * Details of one lost report, opened by tapping its card: the whole description, how to reach the owner (the email
 * or WhatsApp number they chose to share) and Nur's Save button.
 * The fields come in the arguments (no second Firestore read), so the sheet also comes back after rotation.
 * Back or swiping down closes it. The owner's buttons stay on the card.
 */
public class LostDetailsSheet extends BottomSheetDialogFragment {
    private static final String TAG = "lost_details";

    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_DESCRIPTION = "description";
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_LOCATION = "location";
    private static final String ARG_EVENT_DATE = "eventDate";
    private static final String ARG_STATUS = "status";
    private static final String ARG_OWNER = "ownerId";
    private static final String ARG_EMAIL = "contactEmail";
    private static final String ARG_WHATSAPP = "contactWhatsapp";

    /** Opens the sheet unless one is already open; showNow adds it at once, so a fast second tap is ignored. */
    static void show(FragmentManager manager, LostReport report) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        Bundle args = new Bundle();
        args.putString(ARG_ID, report.id);
        args.putString(ARG_TITLE, report.title);
        args.putString(ARG_DESCRIPTION, report.description);
        args.putString(ARG_CATEGORY, report.category);
        args.putString(ARG_LOCATION, report.location);
        args.putString(ARG_EVENT_DATE, report.eventDate);
        args.putString(ARG_STATUS, report.status);
        args.putString(ARG_OWNER, report.ownerId);
        args.putString(ARG_EMAIL, report.contactEmail);
        args.putString(ARG_WHATSAPP, report.contactWhatsapp);
        LostDetailsSheet sheet = new LostDetailsSheet();
        sheet.setArguments(args);
        sheet.showNow(manager, TAG);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.fragment_lost_details, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        BottomSheets.openFully(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentLostDetailsBinding binding = FragmentLostDetailsBinding.bind(view);
        Bundle args = requireArguments();
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        String category = args.getString(ARG_CATEGORY);
        LostStatusViews.show(binding.detailsIcon, binding.detailsStatus, category,
                "returned".equals(args.getString(ARG_STATUS)));
        OptionalText.show(binding.detailsTitle, args.getString(ARG_TITLE));
        OptionalText.show(binding.detailsCategory, CategoryUi.label(category, locale));
        OptionalText.show(binding.detailsLocation, CampusPlaces.label(args.getString(ARG_LOCATION), locale));
        String date = ReportLabels.date(args.getString(ARG_EVENT_DATE), locale).trim();
        OptionalText.show(binding.detailsDate, date.isEmpty() ? "" : getString(R.string.lost_details_date, date));
        OptionalText.show(binding.detailsDescription, args.getString(ARG_DESCRIPTION));
        showContact(binding, args);
        SaveReportButton.attach(this, binding.saveButton, args.getString(ARG_ID));
        ShareReportButton.attach(this, binding.shareButton, R.string.share_type_lost, args.getString(ARG_STATUS),
                args.getString(ARG_TITLE), args.getString(ARG_LOCATION), args.getString(ARG_EVENT_DATE));
        AdminDeleteButton.attach(this, binding.adminDeleteButton, args.getString(ARG_ID));
    }

    /** "Found it? Contact the owner": email and WhatsApp buttons, or what to do when nothing is shared. */
    private void showContact(FragmentLostDetailsBinding binding, Bundle args) {
        FirebaseUser me = Session.currentUser(requireContext());
        String email = LostContact.clean(args.getString(ARG_EMAIL));
        String whatsapp = LostContact.clean(args.getString(ARG_WHATSAPP));
        LostContact.State state = LostContact.of(args.getString(ARG_OWNER), args.getString(ARG_STATUS), email, whatsapp,
                me == null ? null : me.getUid());
        if (state == LostContact.State.RETURNED) return;

        binding.contactTitle.setVisibility(View.VISIBLE);
        switch (state) {
            case OWN_SHARED: OptionalText.show(binding.contactMessage, getString(R.string.lost_contact_own_shared)); break;
            case OWN_NONE: OptionalText.show(binding.contactMessage, getString(R.string.lost_contact_own_none)); break;
            case NONE: OptionalText.show(binding.contactMessage, getString(R.string.lost_contact_none)); break;
            default: OptionalText.show(binding.contactMessage, email); break;
        }
        if (state != LostContact.State.CONTACT) return;

        String title = args.getString(ARG_TITLE);
        if (!email.isEmpty()) {
            binding.contactEmailButton.setVisibility(View.VISIBLE);
            binding.contactEmailButton.setOnClickListener(v -> open(
                    new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + email))
                            .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.lost_contact_email_subject,
                                    title == null ? "" : title)),
                    R.string.found_contact_no_email_app));
        }
        if (!whatsapp.isEmpty()) {
            binding.contactWhatsappButton.setVisibility(View.VISIBLE);
            binding.contactWhatsappButton.setOnClickListener(v -> open(
                    new Intent(Intent.ACTION_VIEW, Uri.parse(LostContact.whatsappLink(whatsapp))),
                    R.string.found_contact_no_whatsapp_app));
        }
    }

    private void open(Intent intent, int noAppMessage) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException error) {
            Toast.makeText(requireContext(), noAppMessage, Toast.LENGTH_LONG).show();
        }
    }
}
