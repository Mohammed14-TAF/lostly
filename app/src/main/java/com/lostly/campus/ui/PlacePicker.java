package com.lostly.campus.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import com.lostly.campus.R;
import com.lostly.campus.data.CampusPlaces;
import com.lostly.campus.databinding.ViewPlacePickerBinding;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The location field of the Lost and Found forms: a dropdown of campus places plus "Other place", which shows a
 * text field. The chosen dropdown entry is kept by the form (so rotation keeps it); the typed text is saved by the
 * view itself.
 */
public final class PlacePicker {
    private final ViewPlacePickerBinding views;
    private final Locale locale;
    private final Consumer<String> onChoice;
    private String choice;

    public PlacePicker(@NonNull ViewPlacePickerBinding views, @StringRes int hint, @NonNull Locale locale,
                       @NonNull String choice, @NonNull Consumer<String> onChoice) {
        this.views = views;
        this.locale = locale;
        this.onChoice = onChoice;
        views.placeLayout.setHint(hint);
        List<String> labels = CampusPlaces.labels(locale);
        labels.add(views.getRoot().getContext().getString(R.string.place_other));
        views.placeInput.setSimpleItems(labels.toArray(new String[0]));
        views.placeInput.setOnItemClickListener((parent, item, position, id) -> {
            this.choice = position < CampusPlaces.KEYS.size() ? CampusPlaces.KEYS.get(position) : CampusPlaces.OTHER;
            onChoice.accept(this.choice);
            setError(null);
            showCustomField();
        });
        views.customPlaceInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                views.customPlaceLayout.setError(null);
            }
            @Override public void afterTextChanged(Editable text) { }
        });
        show(choice);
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

    /** Puts a choice in the dropdown, and shows the text field only for "Other place". */
    private void show(String newChoice) {
        choice = newChoice;
        views.placeInput.setText(CampusPlaces.OTHER.equals(choice)
                ? views.getRoot().getContext().getString(R.string.place_other)
                : CampusPlaces.label(choice, locale), false);
        showCustomField();
    }

    private void showCustomField() {
        views.customPlaceLayout.setVisibility(CampusPlaces.OTHER.equals(choice) ? View.VISIBLE : View.GONE);
    }
}
