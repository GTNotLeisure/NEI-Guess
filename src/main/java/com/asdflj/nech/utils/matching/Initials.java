package com.asdflj.nech.utils.matching;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import dev.vfyjxf.phonin.PhonInConfig;
import dev.vfyjxf.phonin.PhonInSnapshot;
import dev.vfyjxf.phonin.PhoneticSpec;
import dev.vfyjxf.phonin.match.CharNode;

public class Initials {

    private final PhonInSnapshot snapshot;
    private final String keys;

    private Initials(PhonInSnapshot snapshot, String keys) {
        this.snapshot = snapshot;
        this.keys = keys;
    }

    public static Initials compile(PhonInSnapshot snapshot, String input) {
        PhonInConfig config = snapshot.config();
        if (input.length() < 2 || config.spec() != PhoneticSpec.MANDARIN) return null;
        String keys = snapshot.normalizeQuery(input)
            .replace("'", "");
        if (keys.length() < 2) return null;
        boolean quanpin = Phonetics.isQuanpin(config.keyboard());
        for (int i = 0; i < keys.length(); i++) {
            char key = keys.charAt(i);
            if (key < 'a' || key > 'z') return null;
            // These vowels cannot start a Mandarin spelling, but can be shuangpin keys.
            if (quanpin && (key == 'i' || key == 'u' || key == 'v')) return null;
        }
        return new Initials(snapshot, keys);
    }

    public int firstIn(String text, boolean prefixOnly) {
        int last = text.length() - keys.length();
        for (int start = 0; start <= last;) {
            int pos = start;
            int key = 0;
            while (pos < text.length()) {
                int cp = text.codePointAt(pos);
                CharNode node = snapshot.charNode(cp);
                if (!node.canStartWithAscii(keys.charAt(key)) || node.readings().length == 0) break;
                if (++key == keys.length()) return start;
                pos += Character.charCount(cp);
            }
            if (prefixOnly) break;
            start += Character.charCount(text.codePointAt(start));
        }
        return -1;
    }

    public <T> void prioritize(List<T> rows, Function<T, String> name, boolean prefixOnly) {
        if (rows.size() < 2) return;
        List<T> remaining = new ArrayList<>(rows.size());
        int next = 0;
        for (T row : rows) {
            if (firstIn(name.apply(row), prefixOnly) < 0) {
                remaining.add(row);
            } else {
                if (!remaining.isEmpty()) rows.set(next, row);
                next++;
            }
        }
        if (next == 0) return;
        for (T row : remaining) rows.set(next++, row);
    }
}
