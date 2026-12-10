package com.hfstudio.neiguess.client.search;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.oredict.OreDictionary;

import com.asdflj.nech.utils.Match;
import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.hfstudio.neiguess.NEIGuess;
import com.hfstudio.neiguess.api.NEIGuessAPI;
import com.hfstudio.neiguess.client.ItemIndexes;
import com.hfstudio.neiguess.client.Lexicon;

import codechicken.nei.ItemList;
import codechicken.nei.LRUCache;
import codechicken.nei.NEIClientConfig;
import codechicken.nei.SearchField;
import codechicken.nei.search.ModNameFilter;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;
import cpw.mods.fml.common.ModContainer;
import me.towdium.pinin.searchers.Searcher.Logic;
import me.towdium.pinin.searchers.TreeSearcher;

public class ClientSearchAliases implements BiPredicate<String, String> {

    public static final ClientSearchAliases INSTANCE = new ClientSearchAliases();
    private final ThreadLocal<LocalPlan> plans = new ThreadLocal<>();
    private volatile PlanCache sharedPlans;
    private volatile Snapshot snapshot = new Snapshot(
        Map.of(),
        null,
        Map.of(),
        List.of(),
        Map.of(),
        new String[0],
        Map.of());
    private Version publishedVersion;
    private Version pendingVersion;
    private CompletableFuture<Snapshot> pending;
    private long retryAt;
    private long phoneticRevision = -1;
    private boolean initialized;
    private volatile long snapshotRevision;
    private volatile char modPrefix;
    private volatile char orePrefix;

    private ClientSearchAliases() {}

    public void initialize() {
        if (initialized) return;
        initialized = true;
        Match.addMatcher(this);
        if (Minecraft.getMinecraft()
            .getResourceManager() instanceof IReloadableResourceManager manager) {
            manager.registerReloadListener(resources -> {
                Minecraft client = Minecraft.getMinecraft();
                if (client.func_152345_ab()) resourcesReloaded();
                else client.func_152344_a(this::resourcesReloaded);
            });
        }
    }

    private void resourcesReloaded() {
        Lexicon.invalidate();
        if (pending == null && publishedVersion == null
            && Loader.instance()
                .isInState(LoaderState.AVAILABLE))
            startBuild(Version.current());
    }

    public void tick() {
        if (!initialized) return;
        char currentModPrefix = SearchField.searchParser.getRedefinedPrefix('@');
        char currentOrePrefix = SearchField.searchParser.getRedefinedPrefix('$');
        long currentPhoneticRevision = Match.revision();
        boolean queryChanged = modPrefix != currentModPrefix || orePrefix != currentOrePrefix
            || phoneticRevision != currentPhoneticRevision;
        if (queryChanged) {
            modPrefix = currentModPrefix;
            orePrefix = currentOrePrefix;
            phoneticRevision = currentPhoneticRevision;
        }
        Version current = Version.current();
        boolean published = false;
        if (pending != null && pending.isDone()) {
            try {
                if (current.equals(pendingVersion)) {
                    snapshot = pending.join();
                    publishedVersion = current;
                    published = true;
                    NEIGuess.LOG.info(
                        "Published {} shared search aliases for {} item names",
                        snapshot.rules.size(),
                        snapshot.names.size());
                }
            } catch (CompletionException failure) {
                NEIGuess.LOG.error("Could not build search aliases", failure.getCause());
                retryAt = System.nanoTime() + 2_000_000_000L;
            } finally {
                pending = null;
            }
        }
        if (pending == null && !current.equals(publishedVersion)
            && (!current.equals(pendingVersion) || System.nanoTime() - retryAt >= 0)) startBuild(current);
        if (!queryChanged && !published) return;
        snapshotRevision++;
        SearchField.searchParser.clearCache();
        ItemList.updateFilter.restart();
    }

    public long revision() {
        return snapshotRevision;
    }

    @Override
    public boolean test(String text, String query) {
        if (text == null || query == null || query.isBlank()) return false;
        QueryPlan plan = plan(query);
        if (plan.isEmpty()) return false;
        String normalized = normalize(text);
        Metadata metadata = plan.snapshot.names.get(normalized);
        if (metadata != null && plan.matches(metadata)) return true;
        if (plan.modNames.contains(normalized)) return true;
        return plan.matchesOreText(text) || plan.aliases.contains(normalized);
    }

    public boolean matchesItem(ItemStack stack, String query) {
        if (stack == null || stack.getItem() == null || query == null) return false;
        QueryPlan plan = plan(query);
        if (plan.isEmpty()) return false;
        if (!plan.modNames.isEmpty() && plan.modNames.contains(normalize(NativeModAccess.name(stack)))) return true;
        if (!plan.oreMatcher.isEmpty()) {
            for (int id : OreDictionary.getOreIDs(stack)) {
                if (id >= plan.snapshot.oreNames.length ? plan.oreMatcher.matches(OreDictionary.getOreName(id))
                    : plan.matchesOreId(id)) return true;
            }
        }
        return false;
    }

    private QueryPlan plan(String query) {
        Snapshot current = snapshot;
        long revision = Match.revision();
        char currentModPrefix = modPrefix;
        char currentOrePrefix = orePrefix;
        PlanCache cache = sharedPlans;
        if (cache == null || cache.snapshot != current
            || cache.revision != revision
            || cache.modPrefix != currentModPrefix
            || cache.orePrefix != currentOrePrefix) {
            synchronized (this) {
                cache = sharedPlans;
                if (cache == null || cache.snapshot != current
                    || cache.revision != revision
                    || cache.modPrefix != currentModPrefix
                    || cache.orePrefix != currentOrePrefix) {
                    cache = new PlanCache(current, revision, currentModPrefix, currentOrePrefix, new LRUCache<>(128));
                    sharedPlans = cache;
                }
            }
        }
        LocalPlan local = plans.get();
        if (local != null && local.owner == cache && local.query.equals(query)) return local.plan;
        Supplier<QueryPlan> entry;
        synchronized (cache.entries) {
            entry = cache.entries.get(query);
            if (entry == null) {
                entry = Suppliers.memoize(() -> compile(current, normalize(query), currentModPrefix, currentOrePrefix));
                cache.entries.put(query, entry);
            }
        }
        QueryPlan plan = entry.get();
        plans.set(new LocalPlan(cache, query, plan));
        return plan;
    }

    private static QueryPlan compile(Snapshot snapshot, String query, char modPrefix, char orePrefix) {
        char kind = query.isEmpty() ? 0 : query.charAt(0);
        boolean modOnly = kind == '@' || kind == modPrefix;
        boolean oreOnly = kind == '$' || kind == orePrefix;
        String term = modOnly || oreOnly ? query.substring(1) : query;
        if (term.startsWith("\"") && term.endsWith("\"") && term.length() >= 2) {
            term = term.substring(1, term.length() - 1);
        }
        Set<String> modNames = new HashSet<>();
        List<Pattern> ores = new ArrayList<>();
        Set<String> aliases = new HashSet<>();
        if (!term.isEmpty()) {
            List<AliasRule> candidates;
            if (term.length() == 1) {
                candidates = snapshot.singleCharacters.getOrDefault(term, List.of());
            } else if (Match.isPinyinEnabled()) {
                synchronized (Match.context) {
                    candidates = snapshot.index == null ? List.of() : snapshot.index.search(term);
                }
            } else {
                candidates = new ArrayList<>();
                for (AliasRule rule : snapshot.rules) if (rule.alias.contains(term)) candidates.add(rule);
            }
            Set<String> targets = new HashSet<>();
            for (AliasRule rule : candidates) {
                if (modOnly && rule.ore || oreOnly && !rule.ore) continue;
                String key = (rule.ore ? "$" : "@") + rule.target;
                if (!targets.add(key)) continue;
                if (rule.ore) ores.add(rule.pattern);
                else modNames.add(rule.target);
                aliases.addAll(snapshot.aliases.getOrDefault(key, List.of()));
            }
        }
        AliasPatternMatcher oreMatcher = AliasPatternMatcher.of(ores);
        return new QueryPlan(
            snapshot,
            Set.copyOf(modNames),
            oreMatcher,
            new AtomicIntegerArray(oreMatcher.isEmpty() ? 0 : snapshot.oreNames.length),
            LiteralSearchIndex.of(aliases, false));
    }

    private void startBuild(Version version) {
        Map<String, Metadata> names = publishedVersion == null || version.items != publishedVersion.items
            || version.lexicon != publishedVersion.lexicon ? buildNames() : snapshot.names;
        Map<String, String> modNames = new HashMap<>();
        for (ModContainer mod : Loader.instance()
            .getActiveModList()) {
            modNames.put(mod.getModId(), normalize(mod.getName()));
        }
        modNames.putIfAbsent("minecraft", "minecraft");
        List<AliasRule> rules = new ArrayList<>();
        for (Lexicon.Alias alias : Lexicon.mods()
            .values()) {
            String name = modNames.get(alias.target());
            if (name != null) {
                String word = normalize(alias.display());
                rules.add(new AliasRule(word, name, false, null));
                String id = normalize(alias.target());
                if (!id.equals(name)) rules.add(new AliasRule(word, id, false, null));
            }
        }
        List<Lexicon.Alias> ores = new ArrayList<>(
            Lexicon.ores()
                .values());
        for (String ore : Lexicon.oreNames()) {
            String target = "$" + ore;
            ores.add(new Lexicon.Alias(ore, target));
            String display = Lexicon.oreDisplayName(ore);
            if (!ore.equals(display)) ores.add(new Lexicon.Alias(display, target));
        }
        String[] oreNames = OreDictionary.getOreNames();
        pendingVersion = version;
        // The worker owns these collections. Registry and item callbacks stay on the client thread.
        pending = CompletableFuture.supplyAsync(() -> buildSnapshot(names, rules, ores, oreNames, version.mode));
    }

    private static Snapshot buildSnapshot(Map<String, Metadata> names, List<AliasRule> rules, List<Lexicon.Alias> ores,
        String[] oreNames, int mode) {
        Set<String> seen = new HashSet<>();
        Map<String, Pattern> patterns = new HashMap<>();
        for (Lexicon.Alias ore : ores) {
            String alias = ore.display();
            String target = ore.target();
            if (alias == null || alias.isBlank() || !seen.add(alias + '\n' + target)) continue;
            String body = target.startsWith("$") ? target.substring(1) : target;
            Pattern pattern = patterns.computeIfAbsent(body, text -> SearchField.getPattern(text, mode));
            if (pattern != null) rules.add(new AliasRule(normalize(alias), body, true, pattern));
        }
        Map<String, Set<String>> grouped = new HashMap<>();
        Map<String, List<AliasRule>> singleCharacters = new HashMap<>();
        for (AliasRule rule : rules) {
            grouped.computeIfAbsent((rule.ore ? "$" : "@") + rule.target, ignored -> new HashSet<>())
                .add(rule.alias);
            if (rule.alias.length() == 1) singleCharacters.computeIfAbsent(rule.alias, ignored -> new ArrayList<>())
                .add(rule);
        }
        singleCharacters.replaceAll((word, entries) -> List.copyOf(entries));
        Map<String, List<String>> aliases = new HashMap<>();
        grouped.forEach((target, words) -> aliases.put(target, List.copyOf(words)));
        TreeSearcher<AliasRule> index = Match.searcher(Logic.CONTAIN);
        for (int start = 0; start < rules.size(); start += 64) {
            int end = Math.min(start + 64, rules.size());
            synchronized (Match.context) {
                for (int i = start; i < end; i++) {
                    AliasRule rule = rules.get(i);
                    index.put(rule.alias, rule);
                }
            }
        }
        // Forge returns a copy of its ID-to-name table in ID order.
        Map<String, Integer> oreIds = new HashMap<>(oreNames.length);
        for (int id = 0; id < oreNames.length; id++) oreIds.put(oreNames[id], id);
        return new Snapshot(
            names,
            index,
            Map.copyOf(aliases),
            List.copyOf(rules),
            Map.copyOf(oreIds),
            oreNames,
            Map.copyOf(singleCharacters));
    }

    private static Map<String, Metadata> buildNames() {
        Map<String, MutableMetadata> names = new HashMap<>();
        for (ItemStack stack : new ArrayList<>(ItemList.items)) {
            if (stack == null || stack.getItem() == null) continue;
            try {
                String name = normalize(stack.getDisplayName());
                MutableMetadata metadata = names.computeIfAbsent(name, ignored -> new MutableMetadata());
                metadata.modNames.add(normalize(NativeModAccess.name(stack)));
                for (int id : OreDictionary.getOreIDs(stack)) metadata.ores.add(OreDictionary.getOreName(id));
            } catch (RuntimeException ignored) {}
        }
        Map<String, Metadata> immutableNames = new HashMap<>(names.size());
        names.forEach(
            (name, data) -> immutableNames.put(name, new Metadata(Set.copyOf(data.modNames), Set.copyOf(data.ores))));
        return Map.copyOf(immutableNames);
    }

    private record Version(int api, int items, long lexicon, int mode) {

        private static Version current() {
            return new Version(
                NEIGuessAPI.revision(),
                ItemIndexes.generation(),
                Lexicon.revision(),
                NEIClientConfig.getIntSetting("inventory.search.patternMode"));
        }
    }

    private static String normalize(String text) {
        if (text == null) return "";
        String plain = text.indexOf('§') < 0 ? text : EnumChatFormatting.getTextWithoutFormattingCodes(text);
        return plain.trim()
            .toLowerCase(Locale.ROOT);
    }

    private record AliasRule(String alias, String target, boolean ore, Pattern pattern) {}

    private record Metadata(Set<String> modNames, Set<String> ores) {}

    private record Snapshot(Map<String, Metadata> names, TreeSearcher<AliasRule> index,
        Map<String, List<String>> aliases, List<AliasRule> rules, Map<String, Integer> oreIds, String[] oreNames,
        Map<String, List<AliasRule>> singleCharacters) {}

    private record PlanCache(Snapshot snapshot, long revision, char modPrefix, char orePrefix,
        LRUCache<String, Supplier<QueryPlan>> entries) {}

    private record LocalPlan(PlanCache owner, String query, QueryPlan plan) {}

    private record QueryPlan(Snapshot snapshot, Set<String> modNames, AliasPatternMatcher oreMatcher,
        AtomicIntegerArray oreMatches, LiteralSearchIndex aliases) {

        private boolean isEmpty() {
            return modNames.isEmpty() && oreMatcher.isEmpty();
        }

        private boolean matchesOreId(int id) {
            if (id < 0 || id >= oreMatches.length()) return false;
            int cached = oreMatches.get(id);
            if (cached == 0) {
                cached = oreMatcher.matches(snapshot.oreNames[id]) ? 1 : -1;
                oreMatches.set(id, cached);
            }
            return cached > 0;
        }

        private boolean matchesOreText(String text) {
            if (oreMatcher.isEmpty()) return false;
            Integer id = snapshot.oreIds.get(text);
            return id != null ? matchesOreId(id) : oreMatcher.matches(text);
        }

        private boolean matches(Metadata metadata) {
            for (String name : metadata.modNames) if (modNames.contains(name)) return true;
            if (!oreMatcher.isEmpty()) {
                for (String name : metadata.ores) {
                    Integer id = snapshot.oreIds.get(name);
                    if (id != null && matchesOreId(id)) return true;
                }
            }
            return false;
        }
    }

    private static class MutableMetadata {

        private final Set<String> modNames = new HashSet<>();
        private final Set<String> ores = new HashSet<>();
    }

    private static class NativeModAccess extends ModNameFilter {

        private NativeModAccess() {
            super(Pattern.compile(""));
        }

        private static String name(ItemStack stack) {
            synchronized (NativeModAccess.class) {
                return nameFromStack(stack);
            }
        }
    }
}
