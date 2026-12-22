package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * What the Lost details sheet shows about reaching the owner. Plain Java, so it runs in unit tests.
 * The contact fields are opt-in when posting, and the Firestore rules remove them when the report is returned.
 */
final class LostContact {
    private LostContact() { }

    enum State {
        /** The report is returned: nothing to show. */
        RETURNED,
        /** My own report, with something shared: finders can reach me. */
        OWN_SHARED,
        /** My own report, nothing shared: finders can only post a Found report. */
        OWN_NONE,
        /** Someone else's report with an email or a WhatsApp number to use. */
        CONTACT,
        /** Someone else's report with nothing shared. */
        NONE
    }

    @NonNull
    static State of(@Nullable String ownerId, @Nullable String status, @Nullable String email,
                    @Nullable String whatsapp, @Nullable String myUid) {
        if ("returned".equals(status)) return State.RETURNED;
        boolean shared = !clean(email).isEmpty() || !clean(whatsapp).isEmpty();
        boolean mine = myUid != null && !myUid.isEmpty() && myUid.equals(ownerId);
        if (mine) return shared ? State.OWN_SHARED : State.OWN_NONE;
        return shared ? State.CONTACT : State.NONE;
    }

    /** The wa.me chat link for a stored number: "+905321234567" becomes "https://wa.me/905321234567". */
    @NonNull
    static String whatsappLink(@NonNull String number) {
        return "https://wa.me/" + clean(number).replaceAll("[^0-9]", "");
    }

    @NonNull
    static String clean(@Nullable String value) {
        return value == null ? "" : value.trim();
    }
}
