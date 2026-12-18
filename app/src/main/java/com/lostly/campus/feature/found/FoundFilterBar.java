package com.lostly.campus.feature.found;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import com.google.android.material.chip.Chip;
import com.lostly.campus.R;
import com.lostly.campus.databinding.FragmentFoundBrowseBinding;
import com.lostly.campus.databinding.ItemFoundFilterChipBinding;
import com.lostly.campus.ui.CategoryUi;
import java.util.Locale;

/**
 * The Browse filters: search box, category chips, hide-returned switch and "Clear filters".
 * Values live in FoundViewModel, so they survive rotation; {@code onChange} runs after each change.
 */
final class FoundFilterBar {
    private final FragmentFoundBrowseBinding binding;
    private final FoundViewModel viewModel;
    private final LayoutInflater inflater;
    private final Runnable onChange;

    FoundFilterBar(FragmentFoundBrowseBinding binding, FoundViewModel viewModel,
                   LayoutInflater inflater, Runnable onChange) {
        this.binding = binding;
        this.viewModel = viewModel;
        this.inflater = inflater;
        this.onChange = onChange;
        setUpSearch();
        setUpCategories();
        setUpHideReturned();
        binding.clearFilters.setOnClickListener(v -> clear());
    }

    /** Fills the search box and picks the category chip ("" = All), as if the student typed and tapped them. */
    void apply(String query, String categoryKey) {
        View pick = binding.categoryChips.getChildAt(0);
        for (int i = 0; i < binding.categoryChips.getChildCount(); i++) {
            View chip = binding.categoryChips.getChildAt(i);
            if (categoryKey.equals(chip.getTag())) pick = chip;
        }
        binding.categoryChips.check(pick.getId());
        binding.searchInput.setText(query);
        binding.searchInput.setSelection(query.length());
    }

    private void setUpSearch() {
        binding.searchInput.setText(viewModel.searchQuery);
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable text) {
                viewModel.searchQuery = text.toString();
                onChange.run();
            }
        });
    }

    private void setUpCategories() {
        addCategoryChip("", binding.getRoot().getContext().getString(R.string.found_filter_all));
        for (String key : FoundForm.CATEGORIES) addCategoryChip(key, CategoryUi.label(key, Locale.getDefault()));
        binding.categoryChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            viewModel.filterCategory = (String) group.findViewById(checkedIds.get(0)).getTag();
            onChange.run();
        });
    }

    /** The tag holds the category key ("" for All), so the checked chip tells which key is picked. */
    private void addCategoryChip(String key, String label) {
        Chip chip = ItemFoundFilterChipBinding.inflate(inflater, binding.categoryChips, false).getRoot();
        chip.setId(View.generateViewId());
        chip.setTag(key);
        chip.setText(label);
        binding.categoryChips.addView(chip);
        if (key.equals(viewModel.filterCategory)) binding.categoryChips.check(chip.getId());
    }

    private void setUpHideReturned() {
        binding.hideReturned.setChecked(viewModel.hideReturned);
        binding.hideReturned.setOnCheckedChangeListener((button, checked) -> {
            viewModel.hideReturned = checked;
            onChange.run();
        });
    }

    private void clear() {
        viewModel.clearFilters();
        binding.searchInput.setText(null);
        binding.categoryChips.check(binding.categoryChips.getChildAt(0).getId());
        binding.hideReturned.setChecked(false);
        onChange.run();
    }
}
