package com.lostly.campus.feature.lost;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.lostly.campus.databinding.ItemLostReportBinding;
import java.util.Locale;

/** Cards for the Lost list. DiffUtil redraws only the cards that changed when Firestore sends an update. */
final class LostReportAdapter extends ListAdapter<LostReport, LostReportAdapter.Holder> {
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

    LostReportAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemLostReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemLostReportBinding binding;

        Holder(ItemLostReportBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(LostReport report) {
            Locale locale = binding.getRoot().getResources().getConfiguration().getLocales().get(0);
            binding.lostReportTitle.setText(report.title);
            binding.lostReportDetails.setText(report.details(locale));
            String description = report.description == null ? "" : report.description.trim();
            binding.lostReportDescription.setText(description);
            binding.lostReportDescription.setVisibility(description.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }
}
