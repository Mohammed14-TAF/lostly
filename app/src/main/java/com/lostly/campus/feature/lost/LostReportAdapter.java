package com.lostly.campus.feature.lost;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.lostly.campus.R;
import com.lostly.campus.databinding.ItemLostReportBinding;
import com.lostly.campus.ui.OptionalText;
import java.util.Locale;
import java.util.function.Consumer;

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
    private final Consumer<LostReport> onOpen;
    private final OwnerActions actions;

    /**
     * {@code uid} is the signed-in user; the buttons appear only on that user's reports.
     * {@code onOpen} runs when a card is tapped (it opens the details).
     */
    LostReportAdapter(@Nullable String uid, @NonNull Consumer<LostReport> onOpen, @NonNull OwnerActions actions) {
        super(DIFF);
        this.uid = uid;
        this.onOpen = onOpen;
        this.actions = actions;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemLostReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false), onOpen);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position), uid, actions);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemLostReportBinding binding;
        /** The report on this card now; the card is reused for other reports while scrolling. */
        private LostReport report;

        Holder(ItemLostReportBinding binding, Consumer<LostReport> onOpen) {
            super(binding.getRoot());
            this.binding = binding;
            // The tap and its TalkBack label are the same for every report, so they are set once per card.
            itemView.setOnClickListener(v -> onOpen.accept(report));
            ViewCompat.replaceAccessibilityAction(itemView,
                    AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                    itemView.getContext().getString(R.string.lost_show_details), null);
        }

        void bind(LostReport report, @Nullable String uid, OwnerActions actions) {
            this.report = report;
            Locale locale = binding.getRoot().getResources().getConfiguration().getLocales().get(0);
            binding.lostReportTitle.setText(report.title);
            binding.lostReportDetails.setText(report.details(locale));
            OptionalText.show(binding.lostReportDescription, report.description);

            // Cards are reused while scrolling, so everything below is set again for every report.
            LostStatusViews.show(binding.lostReportIcon, binding.lostReportStatus, report.category, report.isReturned());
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

        private static void describe(View view, @StringRes int text, String value) {
            view.setContentDescription(view.getContext().getString(text, value));
        }
    }
}
