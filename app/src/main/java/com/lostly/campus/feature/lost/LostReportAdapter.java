package com.lostly.campus.feature.lost;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.color.MaterialColors;
import com.lostly.campus.R;
import com.lostly.campus.databinding.ItemLostReportBinding;
import java.util.Locale;

/** Cards for the Lost list. DiffUtil redraws only the cards that changed when Firestore sends an update. */
final class LostReportAdapter extends ListAdapter<LostReport, LostReportAdapter.Holder> {
    /** Taps on the buttons that only a report's owner sees. */
    interface OwnerActions {
        void onMarkReturned(@NonNull LostReport report);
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

    /** {@code uid} is the signed-in user; the buttons appear only on that user's reports. */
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

            // Cards are reused while scrolling, so everything below is set again for every report.
            showStatus(report.isReturned());
            binding.lostReportActions.setVisibility(report.isOwnedBy(uid) ? View.VISIBLE : View.GONE);
            int changeable = report.canBeChangedBy(uid) ? View.VISIBLE : View.GONE;
            binding.lostReportMarkReturned.setVisibility(changeable);
            binding.lostReportEdit.setVisibility(changeable);

            // Every owned card has the same buttons, so TalkBack also reads which report they belong to.
            String title = report.title == null ? "" : report.title;
            describe(binding.lostReportMarkReturned, R.string.lost_mark_report, title);
            describe(binding.lostReportEdit, R.string.lost_edit_report, title);
            describe(binding.lostReportDelete, R.string.lost_delete_report, title);
            binding.lostReportMarkReturned.setOnClickListener(v -> actions.onMarkReturned(report));
            binding.lostReportEdit.setOnClickListener(v -> actions.onEdit(report));
            binding.lostReportDelete.setOnClickListener(v -> actions.onDelete(report));
        }

        /**
         * Open: green icon and green badge. Returned: a check mark in a ring and an outlined badge, so the
         * two differ by shape and words too, not only by colour.
         */
        private void showStatus(boolean returned) {
            binding.lostReportIcon.setImageResource(returned ? R.drawable.ic_lost_returned : R.drawable.ic_lost_item);
            binding.lostReportIcon.setBackgroundResource(returned ? R.drawable.bg_lost_icon_returned : R.drawable.bg_lost_icon);

            int label = returned ? R.string.lost_status_returned : R.string.lost_status_open;
            binding.lostReportStatus.setText(label);
            describe(binding.lostReportStatus, R.string.lost_status, itemView.getContext().getString(label));
            binding.lostReportStatus.setBackgroundResource(
                    returned ? R.drawable.bg_lost_status_returned : R.drawable.bg_lost_status_open);
            binding.lostReportStatus.setTextColor(MaterialColors.getColor(binding.lostReportStatus, returned
                    ? com.google.android.material.R.attr.colorOnSurface
                    : com.google.android.material.R.attr.colorOnPrimary));
        }

        private static void describe(View view, @StringRes int text, String value) {
            view.setContentDescription(view.getContext().getString(text, value));
        }
    }
}
