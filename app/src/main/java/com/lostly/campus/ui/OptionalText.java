package com.lostly.campus.ui;

import android.view.View;
import android.widget.TextView;
import androidx.annotation.Nullable;

/** A line that only shows when it has text, such as a report's place, date or description. */
public final class OptionalText {
    private OptionalText() { }

    /** Shows the trimmed text, or hides the view when there is none. */
    public static void show(TextView view, @Nullable CharSequence text) {
        String value = text == null ? "" : text.toString().trim();
        view.setText(value);
        view.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
