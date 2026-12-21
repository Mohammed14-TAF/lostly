package com.lostly.campus.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.data.SearchText;
import com.lostly.campus.databinding.ViewPlacePickerBinding;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The location field of the Lost and Found forms: a dropdown of campus places that narrows as the student types,
 * with "Other place" first, which shows a text field. The chosen entry is kept by the form (so rotation keeps it);
 * the typed text is saved by the view itself.
 */
public final class PlacePicker {
    private final ViewPlacePickerBinding views;
    private final Locale locale;
    private final Consumer<String> onChoice;
    private final Map<String, String> keysByLabel = new HashMap<>();
    private final String otherLabel;
    private final Options options;
    private String choice;

    public PlacePicker(@NonNull ViewPlacePickerBinding views, @StringRes int hint, @NonNull Locale locale,
                       @NonNull String choice, @NonNull Consumer<String> onChoice) {
        this.views = views;
        this.locale = locale;
        this.onChoice = onChoice;
        views.placeLayout.setHint(hint);
        otherLabel = views.getRoot().getContext().getString(R.string.place_other);
        for (String key : CampusPlaces.KEYS) keysByLabel.put(SearchText.normalize(CampusPlaces.label(key, locale)), key);
        keysByLabel.put(SearchText.normalize(otherLabel), CampusPlaces.OTHER);
        options = new Options(views.getRoot().getContext());
        views.placeInput.setAdapter(options);
        // Long names wrap in the closed field; set here because the keyboard still needs its Done key.
        views.placeInput.setHorizontallyScrolling(false);
        views.placeInput.setMaxLines(3);
        views.placeInput.setOnItemClickListener((parent, item, position, id) -> {
            // Picking does not filter, so bring the whole list back; select the name so typing replaces it.
            options.getFilter().filter(null);
            views.placeInput.selectAll();
            setError(null);
        });
        views.customPlaceInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                views.customPlaceLayout.setError(null);
            }
            @Override public void afterTextChanged(Editable text) { }
        });
        show(choice);
        // The choice follows the visible text: half-typed or cleared text means nothing is picked.
        views.placeInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                choose(keysByLabel.getOrDefault(SearchText.normalize(text.toString()), ""));
            }
            @Override public void afterTextChanged(Editable text) { }
        });
    }

    /** What the report stores; "" while nothing is picked. */
    @NonNull
    public String location() {
        Editable typed = views.customPlaceInput.getText();
        return CampusPlaces.value(choice, typed == null ? "" : typed.toString());
    }

    /** Shows a stored location, for editing a report: its place, or "Other place" with the typed text. */
    public void setLocation(@Nullable String location) {
        show(CampusPlaces.choiceFor(location));
        onChoice.accept(choice);
        views.customPlaceInput.setText(CampusPlaces.OTHER.equals(choice) ? location : null);
    }

    /**
     * Shows the error on the field the student has to fix; null clears both. While nothing is picked, any error
     * reads "Choose a place."
     */
    public void setError(@Nullable CharSequence error) {
        if (error != null && choice.isEmpty()) error = views.getRoot().getContext().getString(R.string.place_error_choose);
        boolean typing = CampusPlaces.OTHER.equals(choice);
        views.placeLayout.setError(typing ? null : error);
        views.customPlaceLayout.setError(typing ? error : null);
    }

    /** Moves focus to the field {@link #setError} marks. */
    public void requestFocus() {
        (CampusPlaces.OTHER.equals(choice) ? views.customPlaceLayout : views.placeLayout).requestFocus();
    }

    public void setEnabled(boolean enabled) {
        views.placeLayout.setEnabled(enabled);
        views.customPlaceInput.setEnabled(enabled);
    }

    public void reset() {
        show("");
        views.customPlaceInput.setText(null);
        setError(null);
    }

    private void choose(String newChoice) {
        if (newChoice.equals(choice)) {
            views.placeLayout.setError(null);
            return;
        }
        choice = newChoice;
        onChoice.accept(choice);
        setError(null);
        showCustomField();
    }

    /** Puts a choice in the dropdown, and shows the text field only for "Other place". */
    private void show(String newChoice) {
        choice = newChoice;
        views.placeInput.setText(
                CampusPlaces.OTHER.equals(choice) ? otherLabel : CampusPlaces.label(choice, locale), false);
        options.getFilter().filter(null);
        showCustomField();
    }

    private void showCustomField() {
        views.customPlaceLayout.setVisibility(CampusPlaces.OTHER.equals(choice) ? View.VISIBLE : View.GONE);
    }

    /** "Other place", then the places that match what is typed, A to Z in the app language. */
    private final class Options extends ArrayAdapter<String> {
        private final Filter filter = new Filter() {
            @Override protected FilterResults performFiltering(CharSequence typed) {
                String query = typed == null ? "" : typed.toString();
                List<String> labels = new ArrayList<>();
                labels.add(otherLabel);
                for (String key : CampusPlaces.search(query, locale)) labels.add(CampusPlaces.label(key, locale));
                FilterResults results = new FilterResults();
                results.values = labels;
                results.count = labels.size();
                return results;
            }

            @SuppressWarnings("unchecked")
            @Override protected void publishResults(CharSequence typed, FilterResults results) {
                setNotifyOnChange(false);
                clear();
                addAll((List<String>) results.values);
                notifyDataSetChanged();
            }
        };

        Options(Context context) {
            super(context, R.layout.item_place_option, new ArrayList<>());
            filter.filter(null);
        }

        @NonNull
        @Override public Filter getFilter() {
            return filter;
        }
    }
}
