package com.hfstudio.neiguess.client.source;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.hfstudio.neiguess.api.ISuggestionSource;
import com.hfstudio.neiguess.api.NEIGuessAPI;
import com.hfstudio.neiguess.api.Suggestion;
import com.hfstudio.neiguess.api.Suggestion.Source;
import com.hfstudio.neiguess.client.Lexicon;
import com.hfstudio.neiguess.client.NeiBridge;
import com.hfstudio.neiguess.client.PinyinBridge;
import com.hfstudio.neiguess.client.SearchHistoryStore;
import com.hfstudio.neiguess.client.quest.QuestTracker;
import com.hfstudio.neiguess.config.ModConfig;

public class BuiltinSources {

    public static final String RECENT = "recent";
    public static final String QUEST = "quest";
    public static final String FREQUENT = "frequent";
    public static final String CHAT = "chat";
    public static final String RANDOM = "random";

    private BuiltinSources() {}

    public static void registerAll() {
        NEIGuessAPI.registerSource(new Recent());
        NEIGuessAPI.registerSource(new Quest());
        NEIGuessAPI.registerSource(new Frequent());
        NEIGuessAPI.registerSource(new Chat());
        NEIGuessAPI.registerSource(new Recommend());
    }

    public static int builtinQuota(String id) {
        return switch (id) {
            case RECENT -> ModConfig.quota.recent;
            case QUEST -> ModConfig.quota.quest;
            case FREQUENT -> ModConfig.quota.frequent;
            case CHAT -> ModConfig.quota.chat;
            case RANDOM -> ModConfig.quota.random;
            default -> -1;
        };
    }

    private static List<String> recentWords(int limit) {
        LinkedHashSet<String> set = new LinkedHashSet<>(NeiBridge.neiHistory(limit));
        set.addAll(
            SearchHistoryStore.get()
                .recent(limit));
        List<String> out = new ArrayList<>(set);
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    private static Suggestion word(String w, Source source, String badge) {
        return Suggestion.of(Lexicon.displayOf(w), Lexicon.toQuery(w), source, badge);
    }

    private abstract static class Builtin implements ISuggestionSource {

        private final String id;
        private final Source kind;

        Builtin(String id, Source kind) {
            this.id = id;
            this.kind = kind;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String label() {
            return kind.label();
        }

        @Override
        public int color() {
            return kind.color;
        }

        @Override
        public List<Suggestion> browse(int limit) {
            return browse(limit, null);
        }

        @Override
        public abstract List<Suggestion> browse(int limit, Predicate<Suggestion> accepts);

        protected static List<Suggestion> select(Stream<Suggestion> rows, int limit, Predicate<Suggestion> accepts) {
            return (accepts == null ? rows : rows.filter(accepts)).limit(Math.max(0, limit))
                .collect(Collectors.toCollection(ArrayList::new));
        }
    }

    private static class Recent extends Builtin {

        Recent() {
            super(RECENT, Source.RECENT);
        }

        @Override
        public boolean enabled() {
            return ModConfig.sources.recent;
        }

        @Override
        public List<Suggestion> browse(int limit, Predicate<Suggestion> accepts) {
            return select(
                recentWords(accepts == null ? limit : Integer.MAX_VALUE).stream()
                    .map(w -> word(w, Source.RECENT, "")),
                limit,
                accepts);
        }

        @Override
        public List<Suggestion> match(String input, int limit) {
            return match(input, limit, null);
        }

        @Override
        public List<Suggestion> match(String input, int limit, Predicate<Suggestion> accepts) {
            String typed = input.trim();
            return select(
                recentWords(accepts == null ? 40 : Integer.MAX_VALUE).stream()
                    .filter(
                        w -> !w.equalsIgnoreCase(typed) && PinyinBridge.matches(w, typed, ModConfig.panel.prefixOnly))
                    .map(w -> word(w, Source.RECENT, "")),
                limit,
                accepts);
        }
    }

    private static class Quest extends Builtin {

        Quest() {
            super(QUEST, Source.QUEST);
        }

        @Override
        public boolean enabled() {
            return ModConfig.sources.quest && QuestTracker.available();
        }

        @Override
        public List<Suggestion> browse(int limit, Predicate<Suggestion> accepts) {
            if (accepts == null) return QuestTracker.suggestions(limit);
            return select(
                QuestTracker.suggestions(Integer.MAX_VALUE)
                    .stream(),
                limit,
                accepts);
        }

        @Override
        public List<Suggestion> match(String input, int limit) {
            return match(input, limit, null);
        }

        @Override
        public List<Suggestion> match(String input, int limit, Predicate<Suggestion> accepts) {
            return select(
                QuestTracker.suggestions(accepts == null ? 60 : Integer.MAX_VALUE)
                    .stream()
                    .filter(s -> PinyinBridge.matches(s.display(), input, ModConfig.panel.prefixOnly)),
                limit,
                accepts);
        }
    }

    private static class Frequent extends Builtin {

        Frequent() {
            super(FREQUENT, Source.FREQUENT);
        }

        @Override
        public boolean enabled() {
            return ModConfig.sources.frequent;
        }

        @Override
        public List<Suggestion> browse(int limit, Predicate<Suggestion> accepts) {
            SearchHistoryStore store = SearchHistoryStore.get();
            return select(
                store.frequent(accepts == null ? limit : Integer.MAX_VALUE)
                    .stream()
                    .map(w -> word(w, Source.FREQUENT, "x" + store.countOf(w))),
                limit,
                accepts);
        }
    }

    private static class Chat extends Builtin {

        Chat() {
            super(CHAT, Source.CHAT);
        }

        @Override
        public boolean enabled() {
            return ModConfig.sources.chat;
        }

        @Override
        public List<Suggestion> browse(int limit, Predicate<Suggestion> accepts) {
            return select(
                SearchHistoryStore.get()
                    .chatRecent(accepts == null ? limit : Integer.MAX_VALUE)
                    .stream()
                    .map(w -> Suggestion.of(w, NeiBridge.escape(w), Source.CHAT)),
                limit,
                accepts);
        }
    }

    private static class Recommend extends Builtin {

        private final Random random = new Random();
        private List<String> shuffled = new ArrayList<>();
        private long shuffledAt = 0L;

        Recommend() {
            super(RANDOM, Source.RANDOM);
        }

        @Override
        public boolean enabled() {
            return ModConfig.sources.random;
        }

        @Override
        public List<Suggestion> browse(int limit, Predicate<Suggestion> accepts) {
            List<String> words = Lexicon.recommendWords();
            if (limit < words.size()) {
                long now = System.currentTimeMillis();
                if (now - shuffledAt > 60_000L || shuffled.size() != words.size()) {
                    shuffledAt = now;
                    shuffled = new ArrayList<>(words);
                    Collections.shuffle(shuffled, random);
                }
                words = shuffled;
            }
            return select(
                words.stream()
                    .map(w -> word(w, Source.RANDOM, "")),
                limit,
                accepts);
        }
    }
}
