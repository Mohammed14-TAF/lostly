package com.lostly.campus.feature.lost;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.databinding.FragmentLostDetailsBinding;
import com.lostly.campus.feature.admin.AdminDeleteButton;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.feature.saved.SaveReportButton;
import com.lostly.campus.ui.BottomSheets;
import com.lostly.campus.ui.CategoryUi;
import com.lostly.campus.ui.OptionalText;
import java.util.Locale;

/**
 * Details of one lost report, opened by tapping its card: the whole description and Nur's Save button.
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
        SaveReportButton.attach(this, binding.saveButton, args.getString(ARG_ID));
        AdminDeleteButton.attach(this, binding.adminDeleteButton, args.getString(ARG_ID));
    }
}
