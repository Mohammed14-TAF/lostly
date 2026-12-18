package com.lostly.campus.feature.saved;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.lostly.campus.R;
import com.lostly.campus.data.local.LostlyDatabase;
import com.lostly.campus.data.local.SavedReportRow;
import com.lostly.campus.databinding.FragmentSavedBinding;
import com.lostly.campus.ui.StateMessage;
import java.util.List;

/** Full-screen list of the reports the student saved, with loading and empty states. Tap a row to edit its note or remove it. */
public class SavedScreen extends DialogFragment {
    private static final String TAG = "saved_screen";

    private FragmentSavedBinding binding;

    /** Opens the screen over {@code host}; a second call while it is open is ignored. */
    public static void show(@NonNull Fragment host) {
        FragmentManager manager = host.getChildFragmentManager();
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) return;
        new SavedScreen().show(manager, TAG);
    }

    public SavedScreen() { super(R.layout.fragment_saved); }

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        setStyle(STYLE_NORMAL, R.style.Theme_Lostly);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        Dialog dialog = super.onCreateDialog(state);
        dialog.setCanceledOnTouchOutside(false);
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentSavedBinding.bind(view);
        SavedAdapter adapter = new SavedAdapter(this::openNoteDialog);
        binding.savedList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.savedList.setAdapter(adapter);
        binding.savedClose.setOnClickListener(v -> dismiss());
        StateMessage.show(binding.savedEmpty, R.drawable.ic_saved_bookmark_outline, getText(R.string.saved_empty));
        showLoading();
        LostlyDatabase.get(requireContext()).savedReports().list()
                .observe(getViewLifecycleOwner(), rows -> showRows(adapter, rows));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void showLoading() {
        binding.savedLoading.setVisibility(View.VISIBLE);
        binding.savedEmpty.setVisibility(View.GONE);
        binding.savedList.setVisibility(View.GONE);
    }

    private void showRows(SavedAdapter adapter, List<SavedReportRow> rows) {
        adapter.submitList(rows);
        binding.savedLoading.setVisibility(View.GONE);
        binding.savedEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        binding.savedList.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void openNoteDialog(SavedReportRow row) {
        SavedNoteDialog.show(getChildFragmentManager(), row.reportId, row.title, row.note);
    }
}
