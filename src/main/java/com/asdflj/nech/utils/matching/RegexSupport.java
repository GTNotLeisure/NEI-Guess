package com.asdflj.nech.utils.matching;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;

public class RegexSupport {

    private static final int CACHE_SIZE = 32;
    private static final ThreadLocal<Cache> CACHE = ThreadLocal.withInitial(Cache::new);

    private RegexSupport() {}

    public static Pattern compile(String expression) {
        return cached(CACHE.get().expressions, expression, Pattern::compile);
    }

    public static String literal(Pattern pattern) {
        Search search = search(pattern);
        // Alias and ore indexes use substring matching and cannot enforce anchors.
        return search == null || search.anchored() ? null : search.literal;
    }

    public static Search search(Pattern pattern) {
        Cache cache = CACHE.get();
        if (pattern != cache.pattern) {
            cache.search = cached(cache.searches, pattern, key -> Optional.ofNullable(decode(key))).orElse(null);
            cache.pattern = pattern;
        }
        return cache.search;
    }

    private static <K, V> V cached(Map<K, V> cache, K key, Function<K, V> factory) {
        V result = cache.computeIfAbsent(key, factory);
        if (cache.size() > CACHE_SIZE) {
            Iterator<K> oldest = cache.keySet()
                .iterator();
            oldest.next();
            oldest.remove();
        }
        return result;
    }

    public static String stripFlags(String expression) {
        while (expression.startsWith("(?")) {
            int end = expression.indexOf(')');
            if (end < 3) break;
            for (int index = 2; index < end; index++) {
                if ("idmsuxU-".indexOf(expression.charAt(index)) < 0) return expression;
            }
            expression = expression.substring(end + 1);
        }
        return expression;
    }

    private static Search decode(Pattern pattern) {
        String expression = pattern.pattern();
        if ((pattern.flags() & Pattern.LITERAL) != 0) return new Search(expression, false, false, false, false);
        if ((pattern.flags() & (Pattern.COMMENTS | Pattern.CANON_EQ)) != 0) return null;
        expression = stripFlags(expression);
        boolean startAnchor = expression.startsWith("^");
        int start = startAnchor ? 1 : 0;
        boolean leadingWildcard = expression.startsWith(".*", start);
        if (leadingWildcard) start += 2;
        boolean endAnchor = false;
        boolean trailingWildcard = false;
        StringBuilder literal = new StringBuilder();
        boolean quoted = false;
        for (int index = start; index < expression.length(); index++) {
            char character = expression.charAt(index);
            if (quoted) {
                if (character == '\\' && index + 1 < expression.length() && expression.charAt(index + 1) == 'E') {
                    quoted = false;
                    index++;
                } else literal.append(character);
            } else if (character == '\\' && index + 1 < expression.length()) {
                char escaped = expression.charAt(++index);
                if (escaped == 'Q') quoted = true;
                else if (!Character.isLetterOrDigit(escaped)) literal.append(escaped);
                else return null;
            } else if (character == '$' && index == expression.length() - 1) {
                endAnchor = true;
            } else if (character == '.' && expression.startsWith(".*", index)) {
                int end = expression.endsWith("$") ? expression.length() - 1 : expression.length();
                if (index + 2 != end) return null;
                trailingWildcard = true;
                index++;
            } else if (character != '\\' && ".^$|?*+()[]{}".indexOf(character) < 0) {
                literal.append(character);
            } else return null;
        }
        if (quoted) return null;
        // Pure Han anchors need only the native matcher.
        if ((startAnchor || endAnchor) && literal.codePoints()
            .allMatch(Character::isIdeographic)) return null;
        return new Search(literal.toString(), startAnchor, endAnchor, leadingWildcard, trailingWildcard);
    }

    public record Search(String literal, boolean startAnchor, boolean endAnchor, boolean leadingWildcard,
        boolean trailingWildcard) {

        public boolean anchored() {
            return startAnchor || endAnchor;
        }

        public boolean findAnchored(Pattern pattern, String text) {
            boolean start = startAnchor && !leadingWildcard;
            boolean end = endAnchor && !trailingWildcard;
            boolean ignoreCase = (pattern.flags() & Pattern.CASE_INSENSITIVE) != 0;
            // Keep native line boundaries and ASCII-only case folding.
            if ((!start && !end) || ignoreCase && (pattern.flags() & Pattern.UNICODE_CASE) == 0 || multiline(text)) {
                return pattern.matcher(text)
                    .find();
            }
            int offset = end ? text.length() - literal.length() : 0;
            if (start && offset != 0) return false;
            return text.regionMatches(ignoreCase, offset, literal, 0, literal.length());
        }

        private static boolean multiline(String text) {
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\n' || c == '\r' || c == '\u0085' || c == '\u2028' || c == '\u2029') return true;
            }
            return false;
        }
    }

    private static class Cache {

        private final Map<String, Pattern> expressions = new LinkedHashMap<>(CACHE_SIZE, 0.75f, true);
        private final Map<Pattern, Optional<Search>> searches = new LinkedHashMap<>(CACHE_SIZE, 0.75f, true);
        private Pattern pattern;
        private Search search;
    }
}
