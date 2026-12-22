package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.auth.FirebaseUser;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundDetailsBinding;
import com.lostly.campus.feature.account.Session;
import com.lostly.campus.feature.admin.AdminDeleteButton;
import com.lostly.campus.feature.claims.ClaimsSection;
import com.lostly.campus.feature.saved.SaveReportButton;
import com.lostly.campus.feature.share.ShareReportButton;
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
    private static final String ARG_CONTACT_WHATSAPP = "contactWhatsapp";
    private static final String ARG_HANDOVER = "handover";
    private static final String ARG_DROPOFF_PLACE = "dropoffPlace";
    private static final String ARG_DROPOFF_NOTE = "dropoffNote";
    /** The contact email as last shown, which may differ from the arguments after Share / Stop sharing. */
    private static final String STATE_CONTACT_EMAIL = "currentContactEmail";
    /** The same for the WhatsApp number, after Stop sharing. */
    private static final String STATE_WHATSAPP = "currentWhatsapp";
    private static final String STATE_CLAIMING = "claiming";

    private FragmentFoundDetailsBinding binding;
    private FoundContactViewModel contact;
    /** Present when signed in; it owns the claim listeners. */
    @Nullable private ClaimsSection claims;
    /** Present when signed in; shows Mark returned and Delete on my own report. */
    @Nullable private FoundOwnerActions ownerActions;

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
        args.putString(ARG_CONTACT_WHATSAPP, report.contactWhatsapp);
        args.putString(ARG_HANDOVER, report.handover);
        args.putString(ARG_DROPOFF_PLACE, report.dropoffPlace);
        args.putString(ARG_DROPOFF_NOTE, report.dropoffNote);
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
        showDropoff(details);

        SaveReportButton.attach(this, binding.saveButton, requireArguments().getString(ARG_ID));
        ShareReportButton.attach(this, binding.shareButton, R.string.share_type_found, report.status,
                report.title, report.location, report.eventDate);
        AdminDeleteButton.attach(this, binding.adminDeleteButton, requireArguments().getString(ARG_ID));

        contact = new ViewModelProvider(this).get(FoundContactViewModel.class);
        boolean restored = state != null && state.containsKey(STATE_CONTACT_EMAIL);
        contact.start(restored ? state.getString(STATE_CONTACT_EMAIL) : report.contactEmail,
                restored ? state.getString(STATE_WHATSAPP) : report.contactWhatsapp);
        FoundContactPart contactPart = new FoundContactPart(this, binding, contact, report, this::myUid,
                FoundDetails.showsContact(details.returned, details.dropoff));
        contact.status().observe(getViewLifecycleOwner(), status -> contactPart.show());

        String itemId = requireArguments().getString(ARG_ID);
        String uid = myUid();
        if (itemId != null && uid != null) {
            claims = new ClaimsSection(binding.claims, itemId, uid, state != null && state.getBoolean(STATE_CLAIMING),
                    () -> contact.setShared(itemId, true),
                    () -> {
                        if (binding == null) return;
                        binding.detailsReturned.setVisibility(View.VISIBLE);
                        binding.shareButton.setVisibility(View.GONE);
                        contactPart.hide();
                    });
            claims.start();
            ownerActions = new FoundOwnerActions(this, binding, itemId, uid);
            ownerActions.start();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (contact != null) {
            outState.putString(STATE_CONTACT_EMAIL, contact.contactEmail());
            outState.putString(STATE_WHATSAPP, contact.whatsapp());
        }
        if (claims != null) outState.putBoolean(STATE_CLAIMING, claims.isClaiming());
    }

    @Override
    public void onDestroyView() {
        if (claims != null) claims.stop();
        claims = null;
        if (ownerActions != null) ownerActions.stop();
        ownerActions = null;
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
                args.getString(ARG_CONTACT_EMAIL),
                args.getString(ARG_CONTACT_WHATSAPP),
                args.getString(ARG_HANDOVER),
                args.getString(ARG_DROPOFF_PLACE),
                args.getString(ARG_DROPOFF_NOTE));
    }

    /** "Left at a drop-off point" with the place and the finder's note; hidden for items the finder keeps. */
    private void showDropoff(FoundDetails details) {
        binding.dropoffTitle.setVisibility(details.dropoff ? View.VISIBLE : View.GONE);
        OptionalText.show(binding.dropoffPlace, details.dropoffPlace);
        OptionalText.show(binding.dropoffNote,
                details.dropoffNote.isEmpty() ? "" : getString(R.string.found_details_dropoff_note, details.dropoffNote));
    }

    @Nullable
    private String myUid() {
        FirebaseUser user = Session.currentUser(requireContext());
        return user == null ? null : user.getUid();
    }
}
