package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import java.util.Collections;
import java.util.List;

/** What the Lost list shows. Exactly one state at a time. Plain Java, so it runs in unit tests. */
final class LostListState {
    enum Kind {
        /** Waiting for the first reports. */
        LOADING,
        /**
         * No lost reports in the copy saved on this phone, and the server has not answered yet.
         * Happens on a normal first load and when offline, so the screen keeps loading
         * instead of claiming there are no reports.
         */
        WAITING,
        /** The server confirmed there are no lost reports among the newest reports. */
        EMPTY,
        /** At least one lost report to show. */
        CONTENT,
        /** Firestore refused or failed the request (for example, a rules error). Offer a retry. */
        ERROR
    }

    @NonNull final Kind kind;
    /** The lost reports, newest first. Empty unless the kind is CONTENT. */
    @NonNull final List<LostReport> reports;

    private LostListState(@NonNull Kind kind, @NonNull List<LostReport> reports) {
        this.kind = kind;
        this.reports = reports;
    }

    @NonNull static LostListState loading() { return new LostListState(Kind.LOADING, Collections.emptyList()); }

    @NonNull static LostListState error() { return new LostListState(Kind.ERROR, Collections.emptyList()); }

    /**
     * @param newest    every report from ItemRepository.latest(), lost and found, newest first
     * @param fromCache true when the snapshot came from the phone's saved copy, not the server
     */
    @NonNull
    static LostListState of(@NonNull List<LostReport> newest, boolean fromCache) {
        List<LostReport> lost = LostReport.onlyLost(newest);
        if (!lost.isEmpty()) return new LostListState(Kind.CONTENT, Collections.unmodifiableList(lost));
        return new LostListState(fromCache ? Kind.WAITING : Kind.EMPTY, Collections.emptyList());
    }
}
