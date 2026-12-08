package com.lostly.campus.feature.found;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.List;

/** Category dropdown items that always lists every category, even after rotation restores a picked one. */
final class FoundCategoryAdapter extends ArrayAdapter<String> {
    private final List<String> items;

    FoundCategoryAdapter(Context context, List<String> items) {
        super(context, android.R.layout.simple_list_item_1, new ArrayList<>(items));
        this.items = items;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = items;
                results.count = items.size();
                return results;
            }

            @Override protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }
        };
    }
}
