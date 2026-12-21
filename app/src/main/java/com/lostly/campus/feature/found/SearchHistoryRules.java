package com.lostly.campus.feature.found;

import com.lostly.campus.data.SearchText;
import com.lostly.campus.data.local.SearchHistoryEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Rules for remembering Found searches, in plain Java so they run in unit tests: cleaning a query and deciding whether to record it. */
final class SearchHistoryRules {
    /** A query is cut to this many characters. */
    static final int MAX_LENGTH = 100;
    /** Shorter queries are not worth remembering. */
    static final int MIN_LENGTH = 2;

    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");

    private SearchHistoryRules() { }

    /** Trims, turns runs of spaces into one space and cuts to {@link #MAX_LENGTH}; null becomes "". */
    static String clean(String query) {
        if (query == null) return "";
        String text = SPACES.matcher(query.trim()).replaceAll(" ");
        if (text.length() > MAX_LENGTH) {
            int end = MAX_LENGTH;
            // Do not cut an emoji or other surrogate pair in half.
            if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
            text = text.substring(0, end).trim();
        }
        return text;
    }

    /**
     * True when the cleaned query is long enough and is not the search that was recorded last
     * (same text by the Found search's matching, same category). A null or empty category means "All".
     */
    static boolean shouldRecord(String cleanQuery, String categoryKey, String lastQuery, String lastCategoryKey) {
        if (cleanQuery == null || cleanQuery.codePointCount(0, cleanQuery.length()) < MIN_LENGTH) return false;
        boolean sameQuery = lastQuery != null && sameSearch(cleanQuery, lastQuery);
        return !(sameQuery && normalise(categoryKey).equals(normalise(lastCategoryKey)));
    }

    /**
     * The ids of the saved searches that are the same search as {@code query}. {@code sameCategory} must
     * already be limited to one category. "İstanbul", "istanbul" and "ISTANBUL" are the same search.
     */
    static List<Long> idsOfSame(String query, List<SearchHistoryEntity> sameCategory) {
        List<Long> ids = new ArrayList<>();
        for (SearchHistoryEntity row : sameCategory) {
            if (sameSearch(query, row.query)) ids.add(row.id);
        }
        return ids;
    }

    /** The same text matching the Found search uses: case, Turkish letters and accents are ignored. */
    private static boolean sameSearch(String a, String b) {
        return SearchText.normalize(a).equals(SearchText.normalize(b));
    }

    private static String normalise(String categoryKey) {
        return categoryKey == null ? "" : categoryKey;
    }
}
