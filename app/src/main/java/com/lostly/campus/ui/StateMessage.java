package com.lostly.campus.ui;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.content.res.AppCompatResources;
import com.lostly.campus.R;

/**
 * Shows a loading, empty or error message in a TextView styled Widget.Lostly.Text.State, with the matching icon above it,
 * so every screen shows its states the same way.
 */
public final class StateMessage {
    /** Which icon goes above the text. */
    public enum Kind {
        /** No icon: a progress bar next to the text already says it. */
        LOADING(0),
        /** Nothing here yet. */
        EMPTY(R.drawable.ic_inventory_2),
        /** Search or filters match nothing. */
        NO_MATCHES(R.drawable.ic_search_off),
        /** Could not load: usually the connection. */
        ERROR(R.drawable.ic_cloud_off);

        @DrawableRes final int icon;

        Kind(@DrawableRes int icon) { this.icon = icon; }
    }

    private StateMessage() { }

    public static void show(TextView view, Kind kind, @StringRes int text) {
        show(view, kind.icon, view.getContext().getText(text));
    }

    /** For a text with values in it. */
    public static void show(TextView view, Kind kind, CharSequence text) {
        show(view, kind.icon, text);
    }

    /** For screens with their own empty icon (Saved, Stats). An icon of 0 shows none. */
    public static void show(TextView view, @DrawableRes int icon, CharSequence text) {
        view.setText(text);
        Drawable drawable = icon == 0 ? null : AppCompatResources.getDrawable(view.getContext(), icon);
        if (drawable != null) {
            int size = view.getResources().getDimensionPixelSize(R.dimen.state_icon);
            drawable.setBounds(0, 0, size, size);
        }
        // The style's drawableTint colours it.
        view.setCompoundDrawablesRelative(null, drawable, null, null);
        view.setVisibility(View.VISIBLE);
    }
}
