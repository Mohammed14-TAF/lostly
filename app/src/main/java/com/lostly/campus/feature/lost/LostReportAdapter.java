package com.lostly.campus.feature.lost;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.lostly.campus.R;
import com.lostly.campus.databinding.ItemLostReportBinding;
import java.util.Locale;

/** Cards for the Lost list. DiffUtil redraws only the cards that changed when Firestore sends an update. */
final class LostReportAdapter extends ListAdapter<LostReport, LostReportAdapter.Holder> {
    /** Taps on the buttons that only a report's owner sees. */
    interface OwnerActions {
        void onEdit(@NonNull LostReport report);
        void onDelete(@NonNull LostReport report);
    }

    private static final DiffUtil.ItemCallback<LostReport> DIFF = new DiffUtil.ItemCallback<LostReport>() {
        @Override
        public boolean areItemsTheSame(@NonNull LostReport oldItem, @NonNull LostReport newItem) {
            return oldItem.id.equals(newItem.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull LostReport oldItem, @NonNull LostReport newItem) {
            return oldItem.equals(newItem);
        }
    };

    @Nullable private final String uid;
    private final OwnerActions actions;

    /** {@code uid} is the signed-in user; Edit and Delete appear only on that user's reports. */
    LostReportAdapter(@Nullable String uid, @NonNull OwnerActions actions) {
        super(DIFF);
        this.uid = uid;
        this.actions = actions;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemLostReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position), uid, actions);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemLostReportBinding binding;

        Holder(ItemLostReportBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(LostReport report, @Nullable String uid, OwnerActions actions) {
            Locale locale = binding.getRoot().getResources().getConfiguration().getLocales().get(0);
            binding.lostReportTitle.setText(report.title);
            binding.lostReportDetails.setText(report.details(locale));
            String description = report.description == null ? "" : report.description.trim();
            binding.lostReportDescription.setText(description);
            binding.lostReportDescription.setVisibility(description.isEmpty() ? View.GONE : View.VISIBLE);

            // Cards are reused while scrolling, so hide the buttons again for reports by other students.
            binding.lostReportActions.setVisibility(report.isOwnedBy(uid) ? View.VISIBLE : View.GONE);
            // Every owned card has the same two buttons, so TalkBack also reads which report they belong to.
            String title = report.title == null ? "" : report.title;
            binding.lostReportEdit.setContentDescription(itemView.getContext().getString(R.string.lost_edit_report, title));
            binding.lostReportDelete.setContentDescription(itemView.getContext().getString(R.string.lost_delete_report, title));
            binding.lostReportEdit.setOnClickListener(v -> actions.onEdit(report));
            binding.lostReportDelete.setOnClickListener(v -> actions.onDelete(report));
        }
    }
}
