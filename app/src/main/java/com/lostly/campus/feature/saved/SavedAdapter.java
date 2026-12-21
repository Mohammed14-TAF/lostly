package com.lostly.campus.feature.saved;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.local.SavedReportRow;
import com.lostly.campus.databinding.ItemSavedReportBinding;
import com.lostly.campus.feature.home.ReportLabels;
import com.lostly.campus.ui.CategoryUi;
import java.util.Locale;
import java.util.Objects;

/** The rows of the Saved screen: title, Lost or Found, category, place, date, Returned and the note. */
final class SavedAdapter extends ListAdapter<SavedReportRow, SavedAdapter.Holder> {
    interface OnRowClick { void onClick(SavedReportRow row); }

    private final OnRowClick onClick;

    SavedAdapter(OnRowClick onClick) {
        super(new DiffUtil.ItemCallback<SavedReportRow>() {
            @Override public boolean areItemsTheSame(@NonNull SavedReportRow a, @NonNull SavedReportRow b) {
                return a.reportId.equals(b.reportId);
            }

            @Override public boolean areContentsTheSame(@NonNull SavedReportRow a, @NonNull SavedReportRow b) {
                return a.title.equals(b.title) && a.status.equals(b.status) && a.savedAt == b.savedAt
                        && Objects.equals(a.note, b.note) && a.location.equals(b.location);
            }
        });
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemSavedReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position), onClick);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final ItemSavedReportBinding views;

        Holder(ItemSavedReportBinding views) {
            super(views.getRoot());
            this.views = views;
        }

        void bind(SavedReportRow row, OnRowClick onClick) {
            Locale locale = Locale.getDefault();
            views.savedIcon.setImageResource(CategoryUi.icon(row.categoryKey));
            views.savedTitle.setText(row.title);
            views.savedType.setText("lost".equals(row.type) ? R.string.saved_type_lost : R.string.saved_type_found);
            views.savedReturned.setVisibility("returned".equals(row.status) ? View.VISIBLE : View.GONE);
            views.savedDetails.setText(ReportLabels.join(
                    SavedReportText.categoryName(locale, row.categoryNameEn, row.categoryNameTr, row.categoryNameAr),
                    CampusPlaces.label(row.location, locale), ReportLabels.date(row.eventDate, locale)));
            views.savedNote.setText(row.note);
            views.savedNote.setVisibility(row.note == null ? View.GONE : View.VISIBLE);
            views.getRoot().setOnClickListener(v -> onClick.onClick(row));
        }
    }
}
