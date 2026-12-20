package com.lostly.campus.feature.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import androidx.appcompat.app.AppCompatDelegate;
import org.junit.Test;

public class AppSettingsTest {
    @Test public void themesMapToAndroidNightModes() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppSettings.Theme.SYSTEM.nightMode);
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppSettings.Theme.LIGHT.nightMode);
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppSettings.Theme.DARK.nightMode);
    }

    @Test public void storedKeysReadBack() {
        for (AppSettings.Theme theme : AppSettings.Theme.values()) {
            assertEquals(theme, AppSettings.Theme.fromKey(theme.key));
        }
    }

    @Test public void unknownOrMissingThemeFollowsThePhone() {
        assertEquals(AppSettings.Theme.SYSTEM, AppSettings.Theme.fromKey(null));
        assertEquals(AppSettings.Theme.SYSTEM, AppSettings.Theme.fromKey("purple"));
    }

    @Test public void onlyTranslatedLanguagesAreKept() {
        assertEquals("ar", AppSettings.languageOf("ar"));
        assertEquals("tr", AppSettings.languageOf("tr"));
        assertEquals("en", AppSettings.languageOf("en"));
        assertEquals("", AppSettings.languageOf("fr"));
        assertEquals("", AppSettings.languageOf(null));
    }

    @Test public void languageListStartsWithThePhoneLanguage() {
        assertEquals("", AppSettings.LANGUAGES[0]);
        assertEquals(0, AppSettings.indexOfLanguage(""));
        assertEquals(2, AppSettings.indexOfLanguage("ar"));
        assertEquals(0, AppSettings.indexOfLanguage("xx"));
        assertNotEquals(AppSettings.indexOfLanguage("ar"), AppSettings.indexOfLanguage("tr"));
    }
}
