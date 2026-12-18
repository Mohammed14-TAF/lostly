package com.lostly.campus.ui;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Shared setup for the report details sheets. */
public final class BottomSheets {
    private BottomSheets() { }

    /**
     * Opens the sheet at full height. Otherwise, on a short screen such as a phone in landscape, it opens as a
     * strip that shows only the title and hides the Save button until it is dragged up. Call it from onStart.
     */
    public static void openFully(BottomSheetDialogFragment sheet) {
        if (!(sheet.getDialog() instanceof BottomSheetDialog)) return;
        BottomSheetBehavior<?> behavior = ((BottomSheetDialog) sheet.getDialog()).getBehavior();
        behavior.setSkipCollapsed(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }
}
