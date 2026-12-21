package com.lostly.campus.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.HashSet;
import java.util.Locale;
import org.junit.Test;

public class CampusPlacesTest {
    private static final Locale TURKISH = new Locale("tr");
    private static final Locale ARABIC = new Locale("ar", "EG");

    @Test public void keysAreUniqueAndOtherIsNotOne() {
        assertEquals(CampusPlaces.KEYS.size(), new HashSet<>(CampusPlaces.KEYS).size());
        assertFalse(CampusPlaces.isKnown(CampusPlaces.OTHER));
    }

    @Test public void knownKeysAreNamedInTheAppLanguage() {
        assertEquals("Library", CampusPlaces.label("library", Locale.ENGLISH));
        assertEquals("Kütüphane", CampusPlaces.label("library", TURKISH));
        assertEquals("المكتبة", CampusPlaces.label("library", ARABIC));
        assertEquals("Library", CampusPlaces.label("library", Locale.FRENCH));
    }

    @Test public void everyKeyHasItsOwnNameInAllThreeLanguages() {
        for (Locale locale : new Locale[] {Locale.ENGLISH, TURKISH, ARABIC}) {
            assertEquals(CampusPlaces.KEYS.size(), new HashSet<>(CampusPlaces.labels(locale)).size());
            for (String key : CampusPlaces.KEYS) assertFalse(key, key.equals(CampusPlaces.label(key, locale)));
        }
    }

    @Test public void typedPlacesAreShownAsTheyWereWritten() {
        assertEquals("Block c", CampusPlaces.label("Block c", Locale.ENGLISH));
        assertEquals("Library", CampusPlaces.label("Library", TURKISH));
        assertEquals("", CampusPlaces.label(null, Locale.ENGLISH));
    }

    @Test public void searchNamesCoverEveryLanguage() {
        assertEquals("Library Kütüphane المكتبة", CampusPlaces.allNames("library"));
        assertEquals("", CampusPlaces.allNames("Block c"));
        assertEquals("", CampusPlaces.allNames(null));
    }

    @Test public void storedLocationMapsToTheDropdownAndBack() {
        assertEquals("library", CampusPlaces.choiceFor("library"));
        assertEquals(CampusPlaces.OTHER, CampusPlaces.choiceFor("Block c"));
        assertEquals("", CampusPlaces.choiceFor("  "));
        assertEquals("", CampusPlaces.choiceFor(null));
        assertEquals("library", CampusPlaces.value("library", "ignored"));
        assertEquals("Room 5", CampusPlaces.value(CampusPlaces.OTHER, "Room 5"));
        assertEquals("", CampusPlaces.value("", "ignored"));
    }
}
