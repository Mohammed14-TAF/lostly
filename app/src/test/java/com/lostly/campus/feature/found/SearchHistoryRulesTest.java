package com.lostly.campus.feature.found;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.lostly.campus.data.local.SearchHistoryEntity;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class SearchHistoryRulesTest {
    @Test public void cleanTrimsAndCollapsesSpaces() {
        assertEquals("blue water bottle", SearchHistoryRules.clean("  blue \t water\n  bottle "));
    }

    @Test public void cleanTurnsNullAndSpacesOnlyIntoEmpty() {
        assertEquals("", SearchHistoryRules.clean(null));
        assertEquals("", SearchHistoryRules.clean(""));
        assertEquals("", SearchHistoryRules.clean("  \t "));
    }

    @Test public void cleanKeepsTurkishLetters() {
        assertEquals("İstanbul çanta şemsiye", SearchHistoryRules.clean(" İstanbul   çanta şemsiye "));
    }

    @Test public void cleanCollapsesNonBreakingSpace() {
        assertEquals("a b", SearchHistoryRules.clean("a  b"));
    }

    @Test public void cleanCutsLongTextTo100() {
        assertEquals(100, SearchHistoryRules.clean("a".repeat(150)).length());
    }

    @Test public void cleanDoesNotSplitAnEmojiOrLeaveTrailingSpace() {
        assertEquals("a".repeat(99), SearchHistoryRules.clean("a".repeat(99) + "😀😀"));
        assertEquals("a".repeat(99), SearchHistoryRules.clean("a".repeat(99) + " bbb"));
    }

    @Test public void emptyAndOneCharacterAreNotRecorded() {
        assertFalse(SearchHistoryRules.shouldRecord("", null, "", ""));
        assertFalse(SearchHistoryRules.shouldRecord("a", null, "", ""));
        assertFalse(SearchHistoryRules.shouldRecord(null, null, "", ""));
    }

    @Test public void twoCharactersAreRecorded() {
        assertTrue(SearchHistoryRules.shouldRecord("ab", null, "", ""));
        assertTrue(SearchHistoryRules.shouldRecord("çş", "bags", null, null));
    }

    @Test public void sameAsLastRecordedIsSkippedIgnoringCase() {
        assertFalse(SearchHistoryRules.shouldRecord("Bag", null, "bag", ""));
        assertFalse(SearchHistoryRules.shouldRecord("bag", "bags", "bag", "bags"));
    }

    @Test public void sameQueryWithAnotherCategoryIsRecorded() {
        assertTrue(SearchHistoryRules.shouldRecord("bag", "bags", "bag", ""));
        assertTrue(SearchHistoryRules.shouldRecord("bag", null, "bag", "bags"));
    }

    @Test public void differentQueryIsRecorded() {
        assertTrue(SearchHistoryRules.shouldRecord("bottle", null, "bag", ""));
    }

    private static SearchHistoryEntity row(long id, String query, String category) {
        SearchHistoryEntity row = new SearchHistoryEntity(query, category, 0);
        row.id = id;
        return row;
    }

    @Test public void turkishDottedIIsTheSameSearch() {
        List<SearchHistoryEntity> saved = Arrays.asList(row(1, "İstanbul", null), row(2, "istanbul", null), row(3, "bag", null));
        assertEquals(Arrays.asList(1L, 2L), SearchHistoryRules.idsOfSame("ISTANBUL", saved));
        assertFalse(SearchHistoryRules.shouldRecord("istanbul", null, "İstanbul", ""));
        assertFalse(SearchHistoryRules.shouldRecord("ISTANBUL", null, "istanbul", ""));
    }

    @Test public void turkishCAndPlainCapitalsAreTheSameSearch() {
        assertEquals(Collections.singletonList(5L), SearchHistoryRules.idsOfSame("CANTA", Collections.singletonList(row(5, "çanta", "bags"))));
        assertFalse(SearchHistoryRules.shouldRecord("çanta", "bags", "CANTA", "bags"));
    }

    @Test public void accentsAreIgnored() {
        assertEquals(Collections.singletonList(7L), SearchHistoryRules.idsOfSame("kutuphane", Collections.singletonList(row(7, "Kütüphane", null))));
        assertFalse(SearchHistoryRules.shouldRecord("kutuphane", null, "Kütüphane", ""));
    }

    @Test public void differentCategoryIsADifferentEntry() {
        // The DAO only hands over rows of the new search's own category, so other categories are never deleted.
        assertTrue(SearchHistoryRules.shouldRecord("istanbul", "books", "İstanbul", "bags"));
        assertTrue(SearchHistoryRules.shouldRecord("istanbul", null, "İstanbul", "bags"));
    }

    @Test public void differentTextIsNotTheSameSearch() {
        assertEquals(Collections.emptyList(), SearchHistoryRules.idsOfSame("bag", Collections.singletonList(row(1, "bags", null))));
    }
}
