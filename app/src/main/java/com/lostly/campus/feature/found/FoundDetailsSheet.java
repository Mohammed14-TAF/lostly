package com.lostly.campus.feature.found;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundDetailsBinding;
import java.util.Locale;

/**
 * Details of one found item, opened by tapping a Browse row. The fields come in the arguments
 * (no second Firestore read), so the sheet also comes back after rotation. Back or swiping down closes it.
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

    public static FoundDetailsSheet newInstance(FoundList.Report report) {
        Bundle args = new Bundle();
        args.putString(ARG_ID, report.id);
        args.putString(ARG_TITLE, report.title);
        args.putString(ARG_DESCRIPTION, report.description);
        args.putString(ARG_CATEGORY, report.category);
        args.putString(ARG_LOCATION, report.location);
        args.putString(ARG_EVENT_DATE, report.eventDate);
        args.putString(ARG_STATUS, report.status);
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
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FragmentFoundDetailsBinding binding = FragmentFoundDetailsBinding.bind(view);
        FoundDetails details = FoundDetails.of(reportFromArguments(), Locale.getDefault());
        showText(binding.detailsTitle, details.title);
        binding.detailsReturned.setVisibility(details.returned ? View.VISIBLE : View.GONE);
        showText(binding.detailsCategory, details.category);
        showText(binding.detailsLocation, details.location);
        showText(binding.detailsDate,
                details.date.isEmpty() ? "" : getString(R.string.found_details_date, details.date));
        showText(binding.detailsDescription, details.description);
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
                args.getString(ARG_STATUS));
    }

    /** Missing fields are simply hidden. */
    private static void showText(TextView view, String text) {
        view.setText(text);
        view.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
