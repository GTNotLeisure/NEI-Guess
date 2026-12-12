package com.hfstudio.neiguess.client.search;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.asdflj.nech.utils.Match;

import dev.vfyjxf.phonin.MatchMode;
import dev.vfyjxf.phonin.PhonInSnapshot;
import dev.vfyjxf.phonin.search.TreeSearcher;

public class PhoneticNameIndex {

    private final TreeSearcher<Integer> prefixes;
    private final TreeSearcher<Integer> substrings;

    public PhoneticNameIndex(String[] names) {
        prefixes = Match.searcher(MatchMode.BEGINS);
        substrings = Match.searcher(MatchMode.CONTAINS);
        // Trie insertion only reads code points, so the dictionary can prepare readings in parallel.
        CompletableFuture<Void> readings = Match.isPinyinEnabled()
            ? CompletableFuture.runAsync(() -> prepareReadings(Match.context.snapshot(), names))
            : CompletableFuture.completedFuture(null);
        for (int index = 0; index < names.length; index++) {
            Integer id = index;
            String name = names[index];
            prefixes.put(name, id);
            substrings.put(name, id);
        }
        readings.join();
    }

    private static void prepareReadings(PhonInSnapshot snapshot, String[] names) {
        for (String name : names) {
            for (int pos = 0; pos < name.length();) {
                int cp = name.codePointAt(pos);
                if (cp >= 128) snapshot.charNode(cp);
                pos += Character.charCount(cp);
            }
        }
    }

    public int[] search(String query, boolean prefixOnly) {
        List<Integer> matches = (prefixOnly ? prefixes : substrings).search(query);
        int[] result = new int[matches.size()];
        for (int index = 0; index < result.length; index++) result[index] = matches.get(index);
        return result;
    }
}
