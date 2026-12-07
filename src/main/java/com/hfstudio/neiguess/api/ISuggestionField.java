package com.hfstudio.neiguess.api;

import java.awt.Rectangle;

public interface ISuggestionField {

    String text();

    /** Updates the field through the same change handler as typing. */
    void setText(String text);

    boolean isFocused();

    /** Returns the field bounds in scaled screen coordinates, or {@code null} when unavailable. */
    Rectangle bounds();

    default boolean acceptsSuggestion(Suggestion suggestion) {
        return true;
    }

    /** Change this value when the filter changes so the panel refreshes even if the text stays the same. */
    default long suggestionRevision() {
        return 0;
    }

    /** Returns the text to insert, or {@code null} to skip this suggestion. */
    default String suggestionText(Suggestion suggestion) {
        return suggestion.query();
    }
}
