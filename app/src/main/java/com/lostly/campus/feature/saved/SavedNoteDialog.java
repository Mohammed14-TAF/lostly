package com.lostly.campus.feature.saved;

import android.app.Dialog;
import android.os.Bundle;
import android.text.InputFilter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lostly.campus.R;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.data.local.SavedReportDao;
import com.lostly.campus.databinding.DialogSavedNoteBinding;

/** Small dialog to edit the private note of one saved report (optional, up to 200 characters) or remove it from saved. */
public class SavedNoteDialog extends DialogFragment {
    private static final String TAG = "saved_note";
    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_NOTE = "note";

    static void show(FragmentManager manager, String reportId, String title, @Nullable String note) {
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        Bundle args = new Bundle();
        args.putString(ARG_ID, reportId);
        args.putString(ARG_TITLE, title);
        args.putString(ARG_NOTE, note);
        SavedNoteDialog dialog = new SavedNoteDialog();
        dialog.setArguments(args);
        dialog.show(manager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        DialogSavedNoteBinding views = DialogSavedNoteBinding.inflate(getLayoutInflater());
        views.noteInput.setFilters(new InputFilter[] {new InputFilter.LengthFilter(SavedReportText.MAX_NOTE_LENGTH)});
        // After rotation Android restores the typed text, so only fill the box the first time.
        if (state == null) views.noteInput.setText(requireArguments().getString(ARG_NOTE));
        String reportId = requireArguments().getString(ARG_ID);
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(requireArguments().getString(ARG_TITLE))
                .setView(views.getRoot())
                .setPositiveButton(R.string.saved_note_save, (d, which) -> saveNote(reportId, views))
                .setNeutralButton(R.string.saved_remove, (d, which) -> write(dao -> dao.unsave(reportId)))
                .setNegativeButton(R.string.saved_cancel, null)
                .create();
    }

    private void saveNote(String reportId, DialogSavedNoteBinding views) {
        String note = SavedReportText.cleanNote(String.valueOf(views.noteInput.getText()));
        write(dao -> dao.setNote(reportId, note));
    }

    private void write(DaoWrite change) {
        SavedReportDao dao = LostlyDatabase.get(requireContext()).savedReports();
        LostlyDatabase.WRITE_EXECUTOR.execute(() -> change.run(dao));
    }

    private interface DaoWrite { void run(SavedReportDao dao); }
}
