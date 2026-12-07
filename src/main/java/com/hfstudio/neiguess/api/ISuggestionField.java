package com.hfstudio.neiguess.api;

import java.awt.Rectangle;

/**
 * A client-side text field that can host the NEI Guess suggestion panel.
 * The owning screen remains responsible for editing, focus, and performing its search.
 */
public interface ISuggestionField {

    String text();

    /** Replace the text and notify the owning UI through its normal change path. */
    void setText(String text);

    boolean isFocused();

    /**
     * Current bounds in scaled screen coordinates, after any widget transforms. Return null while hidden or disabled.
     */
    Rectangle bounds();

    /**
     * Translates a selected row to the search syntax of the owning UI. Return null to decline the row.
     */
    default String suggestionText(Suggestion suggestion) {
        return suggestion.query();
    }
}
