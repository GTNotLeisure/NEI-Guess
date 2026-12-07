package com.hfstudio.neiguess.api;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/**
 * A provider of panel rows, registered with {@link NEIGuessAPI#registerSource}. It gets its own page while
 * browsing; its {@link #id()} can be put into the {@code quota.sequence} / {@code quota.extra} config entries.
 * Called on the client thread while the panel is open, so keep it cheap.
 */
public interface ISuggestionSource {

    String id();

    String label();

    default int color() {
        return Suggestion.Source.EXTERNAL.color;
    }

    /** Rows on the mixed page when {@code quota.extra} has no entry. */
    default int defaultQuota() {
        return 1;
    }

    default boolean enabled() {
        return true;
    }

    /** Rows while the search box is empty. */
    List<Suggestion> browse(int limit);

    /**
     * Returns up to limit eligible rows. Large or generated catalogs should filter while traversing their index.
     */
    default List<Suggestion> browse(int limit, Predicate<Suggestion> accepts) {
        return eligibleRows(this::browse, limit, accepts);
    }

    /** Rows while the player types {@code input}. */
    default List<Suggestion> match(String input, int limit) {
        return Collections.emptyList();
    }

    /**
     * Returns up to limit eligible matches in source order. Override to search a scoped catalog directly.
     */
    default List<Suggestion> match(String input, int limit, Predicate<Suggestion> accepts) {
        return eligibleRows(size -> match(input, size), limit, accepts);
    }

    private static List<Suggestion> eligibleRows(IntFunction<List<Suggestion>> load, int limit,
        Predicate<Suggestion> accepts) {
        if (limit <= 0) return Collections.emptyList();
        /*
         * Legacy providers may generate rows indefinitely. Read at most 4096 rows or the requested limit if larger.
         */
        int maxRequest = Math.max(4096, limit);
        int request = limit;
        while (true) {
            List<Suggestion> candidates = load.apply(request);
            List<Suggestion> rows = candidates.stream()
                .filter(Objects::nonNull)
                .filter(accepts)
                .limit(limit)
                .toList();
            if (rows.size() == limit || candidates.size() < request || request == maxRequest) return rows;
            request = Math.min(maxRequest, request * 2);
        }
    }
}
