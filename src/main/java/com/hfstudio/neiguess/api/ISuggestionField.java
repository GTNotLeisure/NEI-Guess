package com.hfstudio.neiguess.api;

import java.awt.Rectangle;

public interface ISuggestionField {

    String text();

    /**
     * Updates the field through the same change handler as typing.
     */
    void setText(String text);

    boolean isFocused();

    /**
     * Returns the field bounds in scaled screen coordinates, or {@code null} when unavailable.
     */
    Rectangle bounds();

    default boolean acceptsSuggestion(Suggestion suggestion) {
        return true;
    }

    /**
     * Change this value when the filter changes independently of the text.
     */
    default long suggestionRevision() {
        return 0;
    }

    /**
     * Defaults to the NEI query. A null value keeps the row visible without a preview or text to insert.
     */
    default String suggestionText(Suggestion suggestion) {
        return suggestion.query();
    }
}
