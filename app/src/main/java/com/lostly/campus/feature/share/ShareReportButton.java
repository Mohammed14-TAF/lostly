package com.lostly.campus.feature.share;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.lostly.campus.R;
import java.util.Locale;

/** The "Share" button of the Lost and Found details sheets: sends {@link ReportShareText} to an app the user picks. */
public final class ShareReportButton {
    private ShareReportButton() { }

    /** Call once in onViewCreated. {@code type} is share_type_lost or share_type_found. Hidden for a returned report. */
    public static void attach(@NonNull Fragment fragment, @NonNull MaterialButton button, @StringRes int type,
                              @Nullable String status, @Nullable String title, @Nullable String location,
                              @Nullable String eventDate) {
        button.setVisibility(ReportShareText.canShare(status) ? View.VISIBLE : View.GONE);
        button.setOnClickListener(v -> {
            // The language the strings come from, so the place and date match them.
            Locale locale = fragment.getResources().getConfiguration().getLocales().get(0);
            share(fragment, ReportShareText.build(fragment.getString(type), fragment.getString(R.string.share_place),
                    fragment.getString(R.string.share_date), fragment.getString(R.string.share_download),
                    title, location, eventDate, locale));
        });
    }

    private static void share(Fragment fragment, String text) {
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        try {
            fragment.startActivity(Intent.createChooser(send, fragment.getString(R.string.share_report)));
        } catch (ActivityNotFoundException noApp) {
            Toast.makeText(fragment.requireContext(), R.string.share_no_app, Toast.LENGTH_LONG).show();
        }
    }
}
