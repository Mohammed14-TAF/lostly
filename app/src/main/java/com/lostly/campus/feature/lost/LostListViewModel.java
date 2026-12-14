package com.lostly.campus.feature.lost;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

/** Keeps the Lost list's reports across screen rotation. */
public class LostListViewModel extends ViewModel {
    /** Created on first use: it reaches Firestore, which needs Firebase to be configured. */
    private LostReportsLiveData reports;

    @NonNull
    LiveData<LostListState> reports() {
        if (reports == null) reports = new LostReportsLiveData();
        return reports;
    }

    void retry() {
        if (reports != null) reports.retry();
    }
}
