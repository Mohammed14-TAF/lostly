package com.lostly.campus.feature.account;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

/** The signed-in student's own reports, lost and found, for the profile screen. */
final class MyReports {
    static final int LIMIT = 50;

    private MyReports() { }

    /**
     * Filters by owner only. Sorting happens in the app, so Firestore needs no extra
     * composite index for this query.
     */
    static Query query(String uid) {
        return FirebaseFirestore.getInstance().collection("items").whereEqualTo("ownerId", uid).limit(LIMIT);
    }

    static List<DocumentSnapshot> newestFirst(List<DocumentSnapshot> reports) {
        List<DocumentSnapshot> sorted = new ArrayList<>(reports);
        sorted.sort((a, b) -> ReportSort.newestFirst(createdMillis(a), createdMillis(b)));
        return sorted;
    }

    private static Long createdMillis(DocumentSnapshot report) {
        Timestamp created = report.getTimestamp("createdAt");
        return created == null ? null : created.toDate().getTime();
    }
}
