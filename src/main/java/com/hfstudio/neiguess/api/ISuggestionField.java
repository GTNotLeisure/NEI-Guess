package com.hfstudio.neiguess.api;

import java.awt.Rectangle;

/**
 * The owning client screen handles editing, focus, and search updates.
 */
public interface ISuggestionField {

    String text();

    /** Notify the owning UI through its normal change path. */
    void setText(String text);

    boolean isFocused();

    /**
     * Current bounds in scaled screen coordinates, after any widget transforms. Return null while hidden or disabled.
     */
    Rectangle bounds();

    /** Return false to exclude an existing NEI Guess candidate from this field's panel. */
    default boolean acceptsSuggestion(Suggestion suggestion) {
        return true;
    }

    /** Change this value when the candidate filter changes without a text edit. */
    default long suggestionRevision() {
        return 0;
    }

    /**
     * Translates a selected row to the search syntax of the owning UI. Return null to decline the row.
     */
    default String suggestionText(Suggestion suggestion) {
        return suggestion.query();
    }
}
