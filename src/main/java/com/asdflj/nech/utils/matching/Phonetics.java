package com.asdflj.nech.utils.matching;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.asdflj.nech.NechConfig;
import com.asdflj.nech.NechConfig.Spell;

import dev.vfyjxf.phonin.AbbrevPolicy;
import dev.vfyjxf.phonin.CompiledQuery;
import dev.vfyjxf.phonin.Keyboard;
import dev.vfyjxf.phonin.PhonInConfig;
import dev.vfyjxf.phonin.PhonInEngine;
import dev.vfyjxf.phonin.PhoneticSpec;
import dev.vfyjxf.phonin.fuzzy.FuzzyRules;
import dev.vfyjxf.phonin.match.Backtrack;
import dev.vfyjxf.phonin.match.Backtrack.Source;
import dev.vfyjxf.phonin.util.PinyinInitials;

public class Phonetics {

    private Phonetics() {}

    public static PhonInEngine create() {
        PhonInConfig config = configuration();
        return PhonInEngine.builder(config)
            .dictionaries(dict -> {
                dict.putCharTable(PhoneticSpec.MANDARIN, MandarinDictionary.load());
                if (config.spec() != PhoneticSpec.MANDARIN) dict.loadClasspath(config.spec());
            })
            .build();
    }

    public static void reload(PhonInEngine engine) {
        PhonInConfig config = configuration();
        if (config.fingerprint() != engine.config()
            .fingerprint()) engine.reloadConfig(config);
    }

    private static PhonInConfig configuration() {
        Spell layout = NechConfig.KeyboardType;
        PhonInConfig.Builder builder = PhonInConfig.builder(layout.spec);
        if (layout.spec == PhoneticSpec.ZHUYIN) {
            return builder.keyboard(layout.get())
                .fuzzy(FuzzyRules.ZHUYIN_ZH_Z, NechConfig.EnableFZh2Z)
                .fuzzy(FuzzyRules.ZHUYIN_SH_S, NechConfig.EnableFSh2S)
                .fuzzy(FuzzyRules.ZHUYIN_CH_C, NechConfig.EnableFCh2C)
                .build();
        }
        return builder.keyboard(new PinyinKeyboard(layout.get()))
            .abbrevPolicy(AbbrevPolicy.INITIALS)
            .fuzzy(FuzzyRules.ZH_Z, NechConfig.EnableFZh2Z)
            .fuzzy(FuzzyRules.SH_S, NechConfig.EnableFSh2S)
            .fuzzy(FuzzyRules.CH_C, NechConfig.EnableFCh2C)
            .fuzzy(FuzzyRules.ANG_AN, NechConfig.EnableFAng2An)
            .fuzzy(FuzzyRules.ING_IN, NechConfig.EnableFIng2In)
            .fuzzy(FuzzyRules.ENG_EN, NechConfig.EnableFEng2En)
            .fuzzy(FuzzyRules.U_V, NechConfig.EnableFU2V)
            .build();
    }

    public static boolean isQuanpin(Keyboard keyboard) {
        return keyboard instanceof PinyinKeyboard pinyin && pinyin.layout.isIdentity();
    }

    public static boolean endsWith(String text, CompiledQuery query) {
        String keys = query.normalizedQuery();
        if (keys.isEmpty()) return true;
        // Each matched code point consumes at least one key.
        int offset = text.length();
        boolean supplementary = false;
        for (int remaining = keys.length(); remaining > 0 && offset > 0; remaining--) {
            int codePoint = text.codePointBefore(offset);
            offset -= Character.charCount(codePoint);
            if (offset == 0) return query.matches(text);
            supplementary |= Character.isSupplementaryCodePoint(codePoint);
            if (query.snapshot()
                .charNode(codePoint)
                .matchBits(keys, 0, false) == 0) continue;
            // Backtrack advances one index per code point. Delegate surrogate pairs to PhonIn.
            if (supplementary ? query.matches(text.substring(offset))
                : Backtrack.run(new Suffix(text, query), offset, keys, 0, false)) return true;
        }
        return false;
    }

    private record Suffix(String text, CompiledQuery query) implements Source {

        @Override
        public boolean end(int pos) {
            return pos >= text.length();
        }

        @Override
        public int matchBitsAt(int pos, int queryOff) {
            return query.snapshot()
                .charNodeBmp(text.charAt(pos))
                .matchBits(query.normalizedQuery(), queryOff, false);
        }
    }

    private static class PinyinKeyboard implements Keyboard {

        private final Keyboard layout;
        private final Map<String, String[]> spellings = new ConcurrentHashMap<>();

        private PinyinKeyboard(Keyboard layout) {
            this.layout = layout;
        }

        @Override
        public String id() {
            return "nech:" + layout.id();
        }

        @Override
        public boolean isIdentity() {
            return false;
        }

        @Override
        public String normalizeQuery(String query) {
            return layout.normalizeQuery(query)
                .replace('’', '\'');
        }

        @Override
        public String encode(String syllable) {
            return layout.encode(syllable);
        }

        @Override
        public String[] encodeAll(String syllable) {
            return spellings.computeIfAbsent(syllable, this::expand);
        }

        private String[] expand(String syllable) {
            List<String> forms = new ArrayList<>(5);
            for (String code : layout.encodeAll(syllable)) addForms(forms, code);
            return forms.toArray(new String[0]);
        }

        private void addForms(List<String> forms, String code) {
            // A separator can only follow a complete syllable or an accepted abbreviation.
            forms.add(code);
            forms.add(code + "'");
            if (code.length() > 1) forms.add(code.charAt(0) + "'");
            // PhonIn supplies the first key. Keep the full retroflex onset as a second path.
            if (layout.isIdentity() && PinyinInitials.length(code) == 2) {
                String onset = code.substring(0, 2);
                forms.add(onset);
                forms.add(onset + "'");
            }
        }
    }
}
