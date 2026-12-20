package com.lostly.campus.feature.account;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * The student's own app settings: light / dark theme and app language.
 * The theme is kept in SharedPreferences and applied by MainActivity before it draws anything.
 * The language uses Android's per-app language (AppCompatDelegate.setApplicationLocales), which AppCompat
 * remembers by itself (autoStoreLocales in the manifest) and which also shows in Android 13+ app settings.
 */
public final class AppSettings {
    private static final String PREFS = "lostly_settings";
    private static final String KEY_THEME = "theme";

    /** Light, dark, or whatever the phone uses. */
    public enum Theme {
        SYSTEM("system", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
        LIGHT("light", AppCompatDelegate.MODE_NIGHT_NO),
        DARK("dark", AppCompatDelegate.MODE_NIGHT_YES);

        public final String key;
        public final int nightMode;

        Theme(String key, int nightMode) {
            this.key = key;
            this.nightMode = nightMode;
        }

        /** Unknown or missing values fall back to SYSTEM. */
        @NonNull
        public static Theme fromKey(@Nullable String key) {
            for (Theme theme : values()) {
                if (theme.key.equals(key)) return theme;
            }
            return SYSTEM;
        }
    }

    /** Language tags the app is translated into; "" means the phone's language. */
    public static final String[] LANGUAGES = {"", "en", "ar", "tr"};

    private AppSettings() { }

    @NonNull
    public static Theme theme(@NonNull Context context) {
        return Theme.fromKey(prefs(context).getString(KEY_THEME, null));
    }

    /** Call before the activity draws (MainActivity.onCreate, before super). */
    public static void applyTheme(@NonNull Context context) {
        AppCompatDelegate.setDefaultNightMode(theme(context).nightMode);
    }

    /** Saves and applies the theme; open screens redraw by themselves. */
    public static void setTheme(@NonNull Context context, @NonNull Theme theme) {
        prefs(context).edit().putString(KEY_THEME, theme.key).apply();
        AppCompatDelegate.setDefaultNightMode(theme.nightMode);
    }

    /** The chosen language tag, or "" when the app follows the phone. */
    @NonNull
    public static String language() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        return languageOf(locales.isEmpty() || locales.get(0) == null ? null : locales.get(0).getLanguage());
    }

    /** Switches the app's language ("" = the phone's); open screens redraw by themselves. */
    public static void setLanguage(@NonNull String tag) {
        AppCompatDelegate.setApplicationLocales(tag.isEmpty()
                ? LocaleListCompat.getEmptyLocaleList()
                : LocaleListCompat.forLanguageTags(tag));
    }

    /** Maps a stored language to one of {@link #LANGUAGES}; anything else counts as the phone's language. */
    @NonNull
    static String languageOf(@Nullable String language) {
        if (language == null) return "";
        for (String tag : LANGUAGES) {
            if (!tag.isEmpty() && tag.equals(language)) return tag;
        }
        return "";
    }

    /** Position of a tag in {@link #LANGUAGES}, for the language list. */
    public static int indexOfLanguage(@NonNull String tag) {
        for (int i = 0; i < LANGUAGES.length; i++) {
            if (LANGUAGES[i].equals(tag)) return i;
        }
        return 0;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
