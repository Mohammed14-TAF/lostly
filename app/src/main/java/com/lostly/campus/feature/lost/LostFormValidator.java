package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.lostly.campus.data.Categories;
import java.time.LocalDate;

/**
 * Checks each field of the lost-report form so the screen can show an error under the right field.
 *
 * The limits match the shared contract in docs/TEAM_PLAN.md and data/ItemDraft, and the category must be
 * one of the shared keys in data/Categories. ItemDraft.validate() still runs before saving as the final
 * check; this class only makes the errors friendlier.
 */
final class LostFormValidator {
    static final int TITLE_MAX = 100;
    static final int DESCRIPTION_MAX = 2000;
    static final int LOCATION_MAX = 120;

    enum Error { REQUIRED, TOO_LONG, INVALID_DATE, FUTURE_DATE }

    /** One error (or null) per field. */
    static final class Result {
        @Nullable final Error title, description, category, location, eventDate;

        Result(@Nullable Error title, @Nullable Error description, @Nullable Error category,
               @Nullable Error location, @Nullable Error eventDate) {
            this.title = title;
            this.description = description;
            this.category = category;
            this.location = location;
            this.eventDate = eventDate;
        }

        boolean isValid() {
            return title == null && description == null && category == null && location == null && eventDate == null;
        }
    }

    private LostFormValidator() { }

    /**
     * @param category  the stored category key from Categories.KEYS, e.g. "keys"
     * @param eventDate the stored date, e.g. "2026-12-06"
     * @param today     today's date on the phone; the item cannot be lost in the future
     */
    @NonNull
    static Result validate(@Nullable String title, @Nullable String description, @Nullable String category,
                           @Nullable String location, @Nullable String eventDate, @NonNull LocalDate today) {
        return new Result(
                text(title, TITLE_MAX),
                text(description, DESCRIPTION_MAX),
                Categories.isKnown(category) ? null : Error.REQUIRED, // the screen asks to choose one
                text(location, LOCATION_MAX),
                date(eventDate, today));
    }

    @Nullable
    private static Error text(@Nullable String value, int max) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) return Error.REQUIRED;
        if (clean.length() > max) return Error.TOO_LONG;
        return null;
    }

    @Nullable
    private static Error date(@Nullable String value, @NonNull LocalDate today) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty()) return Error.REQUIRED;
        LocalDate date = LostDates.parse(clean);
        if (date == null) return Error.INVALID_DATE;
        if (date.isAfter(today)) return Error.FUTURE_DATE;
        return null;
    }
}
