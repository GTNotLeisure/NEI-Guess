package com.asdflj.nech.utils;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.asdflj.nech.utils.matching.InputPlanCache;
import com.asdflj.nech.utils.matching.Phonetics;
import com.asdflj.nech.utils.matching.QueryParser;
import com.asdflj.nech.utils.matching.RegexSupport;
import com.asdflj.nech.utils.matching.RegexSupport.Search;

import dev.vfyjxf.phonin.CompiledQuery;
import dev.vfyjxf.phonin.MatchMode;
import dev.vfyjxf.phonin.PhonInEngine;
import dev.vfyjxf.phonin.search.TreeSearcher;

public class Match {

    public static final PhonInEngine context = Phonetics.create();
    public static final List<ITextFunction<String, String>> textMiddleware = new CopyOnWriteArrayList<>();
    public static final List<IInputFunction<String, Set<String>>> inputMiddleware = new CopyOnWriteArrayList<>();
    private static final List<BiPredicate<String, String>> additionalMatchers = new CopyOnWriteArrayList<>();
    private static final InputPlanCache inputCache = new InputPlanCache(32);
    private static final ThreadLocal<Query> queries = new ThreadLocal<>();
    private static final AtomicLong revision = new AtomicLong();
    private static volatile boolean pinyinEnabled = true;

    public static boolean isPinyinEnabled() {
        return pinyinEnabled;
    }

    public static void setPinyinEnabled(boolean enabled) {
        if (pinyinEnabled == enabled) return;
        pinyinEnabled = enabled;
        refreshInput();
    }

    public static void addMatcher(BiPredicate<String, String> matcher) {
        additionalMatchers.add(Objects.requireNonNull(matcher, "matcher"));
        refreshInput();
    }

    public static long revision() {
        return revision.get();
    }

    public static <T> TreeSearcher<T> searcher(MatchMode mode) {
        return context.newTreeSearcher(mode);
    }

    private record Query(String input, CompiledQuery compiled) {}

    private static CompiledQuery compiled(String input) {
        Query query = queries.get();
        if (query == null || !query.input.equals(input) || query.compiled.snapshot() != context.snapshot()) {
            query = new Query(input, context.compile(input));
            queries.set(query);
        }
        return query.compiled;
    }

    public static int rank(Object owner, String text, String query) {
        return contains(text, query) ? 1 : 0;
    }

    public static boolean contains(String text, CharSequence query) {
        return containsText(text, query) || query != null && additionalMatch(text, query.toString());
    }

    public static boolean containsText(String text, CharSequence query) {
        if (text == null || query == null) return false;
        String input = query.toString();
        if (text.contains(input)) return true;
        String processed = text;
        for (Function<String, String> middleware : textMiddleware) {
            try {
                String value = middleware.apply(processed);
                if (value != null) processed = value;
            } catch (RuntimeException ignored) {}
        }
        for (String term : inputCache.terms(input, revision.get(), inputMiddleware)) {
            if (term.equals(input) && processed == text) {
                if (!phoneticContains(text, term)) return false;
            } else if (!containsRaw(processed, term)) return false;
        }
        return true;
    }

    public static boolean containsRaw(String text, String query) {
        if (text == null || query == null) return false;
        return text.contains(query) || phoneticContains(text, query);
    }

    private static boolean phoneticContains(String text, String query) {
        return pinyinEnabled && !isAscii(text) && compiled(query).contains(text);
    }

    public static boolean begins(String text, String query) {
        return beginsRaw(text, query) || additionalMatch(text, query);
    }

    public static boolean beginsRaw(String text, String query) {
        if (text == null || query == null) return false;
        if (text.startsWith(query)) return true;
        if (!pinyinEnabled || isAscii(text)) return false;
        return compiled(query).begins(text);
    }

    public static boolean contains(CharSequence text, CharSequence query) {
        return text != null && contains(text.toString(), query);
    }

    public static boolean containsIgnoreCase(CharSequence text, CharSequence query) {
        return text != null && query != null
            && contains(
                text.toString()
                    .toLowerCase(Locale.ROOT),
                query.toString()
                    .toLowerCase(Locale.ROOT));
    }

    public static boolean containsIgnoreCase(String text, String query) {
        return containsIgnoreCase((CharSequence) text, query);
    }

    public static boolean contains(CharSequence text, CharSequence query, boolean ignoreCase) {
        return ignoreCase ? containsIgnoreCase(text, query) : contains(text, query);
    }

    public static boolean equals(String text, Object query) {
        if (text == null || !(query instanceof String input)) return false;
        if (text.equals(input)) return true;
        if (!pinyinEnabled || isAscii(text)) return false;
        return compiled(input).matches(text);
    }

    public static Matcher matcher(Pattern pattern, CharSequence text) {
        return matcher(pattern, text, pattern.matcher(text));
    }

    public static boolean find(Pattern pattern, CharSequence text) {
        return find(pattern, text, true);
    }

    public static boolean findText(Pattern pattern, CharSequence text) {
        // NEI resolves aliases against the actual stack after checking every display name.
        return find(pattern, text, false);
    }

    private static boolean find(Pattern pattern, CharSequence text, boolean includeAliases) {
        Search search = RegexSupport.search(pattern);
        if (search != null && search.anchored() && text instanceof String value) {
            return search.findAnchored(pattern, value) || phoneticMatch(value, search, false);
        }
        if (pattern.matcher(text)
            .find()) return true;
        if (search == null) return false;
        String value = text.toString();
        if (search.anchored()) return phoneticMatch(value, search, false);
        String literal = search.literal();
        if ((pattern.flags() & Pattern.CASE_INSENSITIVE) != 0) {
            value = value.toLowerCase(Locale.ROOT);
            literal = literal.toLowerCase(Locale.ROOT);
        }
        return includeAliases ? contains(value, literal) : containsText(value, literal);
    }

    public static Matcher matcher(Pattern pattern, CharSequence text, Matcher original) {
        return matcher(pattern, text, original, true);
    }

    public static Matcher matcher(Pattern pattern, CharSequence text, Matcher original, boolean includeAliases) {
        Search search = RegexSupport.search(pattern);
        if (search == null) return original;
        if (original.regionStart() != 0 || original.regionEnd() != text.length() || original.pattern() != pattern)
            return original;
        String value = text.toString();
        String literal = search.literal();
        if (search.anchored()) {
            return phoneticMatch(value, search, false) ? original.reset(literal) : original;
        }
        if (value.contains(literal)) return original;
        if ((pattern.flags() & Pattern.CASE_INSENSITIVE) != 0) {
            value = value.toLowerCase(Locale.ROOT);
            literal = literal.toLowerCase(Locale.ROOT);
        }
        if (includeAliases ? contains(value, literal) : containsText(value, literal)) {
            // Mixin callers consume find only; preserve native expressions and flags.
            return pattern.matcher(literal);
        }
        return original;
    }

    public static boolean matches(String text, String expression) {
        Pattern pattern = RegexSupport.compile(expression);
        if (pattern.matcher(text)
            .matches()) return true;
        Search search = RegexSupport.search(pattern);
        if (search == null) return false;
        if (search.anchored()) return phoneticMatch(text, search, true);
        String literal = search.literal();
        if ((pattern.flags() & Pattern.CASE_INSENSITIVE) != 0) {
            text = text.toLowerCase(Locale.ROOT);
            literal = literal.toLowerCase(Locale.ROOT);
        }
        if (search.leadingWildcard() && search.trailingWildcard()) return contains(text, literal);
        if (search.trailingWildcard()) return begins(text, literal);
        if (search.leadingWildcard()) return pinyinEnabled && Phonetics.endsWith(text, compiled(literal));
        return equals(text, literal) || additionalMatch(text, literal);
    }

    private static boolean phoneticMatch(String text, Search search, boolean whole) {
        if (!pinyinEnabled || isAscii(text)) return false;
        CompiledQuery query = compiled(search.literal());
        boolean start = (whole || search.startAnchor()) && !search.leadingWildcard();
        boolean end = (whole || search.endAnchor()) && !search.trailingWildcard();
        if (start) return end ? query.matches(text) : query.begins(text);
        return end ? Phonetics.endsWith(text, query) : query.contains(text);
    }

    public static String literalPattern(Pattern pattern) {
        return RegexSupport.literal(pattern);
    }

    public static List<String> queryTerms(String query) {
        return QueryParser.terms(query);
    }

    public static boolean matchesTerms(String text, List<String> terms) {
        if (text == null || terms.isEmpty()) return false;
        String foldedText = text.toLowerCase(Locale.ROOT);
        for (String term : terms) if (!contains(foldedText, term.toLowerCase(Locale.ROOT))) return false;
        return true;
    }

    public static boolean queryContains(String text, String query) {
        if (text == null || query == null) return false;
        List<String> terms = QueryParser.foldedTerms(query);
        if (terms.isEmpty()) return false;
        String foldedText = text.toLowerCase(Locale.ROOT);
        for (String term : terms) if (!contains(foldedText, term)) return false;
        return true;
    }

    public static boolean orQuery(boolean original, String text, String query) {
        return original || queryContains(text, query);
    }

    private static boolean additionalMatch(String text, String query) {
        if (text == null || query == null) return false;
        for (BiPredicate<String, String> matcher : additionalMatchers) {
            try {
                if (matcher.test(text, query)) return true;
            } catch (RuntimeException ignored) {}
        }
        return false;
    }

    private static boolean isAscii(String text) {
        for (int index = 0; index < text.length(); index++) if (text.charAt(index) >= 128) return false;
        return true;
    }

    public static void onConfigChange() {
        refresh();
    }

    public static void refreshInput() {
        revision.incrementAndGet();
        inputCache.clear();
    }

    public static void refresh() {
        Phonetics.reload(context);
        refreshInput();
    }
}
