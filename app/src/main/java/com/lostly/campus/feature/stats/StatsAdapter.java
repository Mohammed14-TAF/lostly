package com.lostly.campus.feature.stats;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.lostly.campus.R;
import com.lostly.campus.data.local.CategoryStatsRow;
import com.lostly.campus.databinding.ItemStatsCategoryBinding;
import com.lostly.campus.feature.saved.SavedReportText;
import com.lostly.campus.ui.CategoryUi;
import java.util.List;
import java.util.Locale;

/** The category rows of the Stats screen: name, Lost and Found counts, and a bar sized by the category total. */
final class StatsAdapter extends ListAdapter<CategoryStatsRow, StatsAdapter.Holder> {
    private int maxTotal;

    StatsAdapter() {
        super(new DiffUtil.ItemCallback<CategoryStatsRow>() {
            @Override public boolean areItemsTheSame(@NonNull CategoryStatsRow a, @NonNull CategoryStatsRow b) {
                return a.categoryKey.equals(b.categoryKey);
            }

            @Override public boolean areContentsTheSame(@NonNull CategoryStatsRow a, @NonNull CategoryStatsRow b) {
                return a.total == b.total && a.lost == b.lost && a.found == b.found;
            }
        });
    }

    /** Shows {@code rows}; the bars are measured against {@code maxTotal}, the biggest category total. */
    void submit(List<CategoryStatsRow> rows, int maxTotal) {
        this.maxTotal = maxTotal;
        // A new max changes every bar, so rebind all rows even when only the max moved.
        submitList(rows, this::notifyDataSetChanged);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemStatsCategoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position), maxTotal);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemStatsCategoryBinding views;

        Holder(ItemStatsCategoryBinding views) {
            super(views.getRoot());
            this.views = views;
        }

        void bind(CategoryStatsRow row, int maxTotal) {
            String name = SavedReportText.categoryName(
                    Locale.getDefault(), row.categoryNameEn, row.categoryNameTr, row.categoryNameAr);
            views.statsRowIcon.setImageResource(CategoryUi.icon(row.categoryKey));
            views.statsRowName.setText(name);
            views.statsRowCounts.setText(views.getRoot().getContext()
                    .getString(R.string.stats_row_counts, row.lost, row.found));
            int percent = StatsMath.barPercent(row.total, maxTotal);
            setWeight(views.statsRowFill, percent);
            views.getRoot().setContentDescription(views.getRoot().getContext()
                    .getResources().getQuantityString(R.plurals.stats_row_description, row.total, name, row.total));
        }

        private static void setWeight(View view, int weight) {
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
            params.weight = weight;
            view.setLayoutParams(params);
        }
    }
}
