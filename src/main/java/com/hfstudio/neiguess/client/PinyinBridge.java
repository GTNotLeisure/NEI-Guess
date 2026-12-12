package com.hfstudio.neiguess.client;

import java.util.Locale;

import com.asdflj.nech.integration.nei.ButtonConstants;
import com.asdflj.nech.integration.nei.NEIConfig;
import com.asdflj.nech.utils.Match;
import com.asdflj.nech.utils.matching.Initials;

public class PinyinBridge {

    private PinyinBridge() {}

    public static Initials initials(String query) {
        if (!Match.isPinyinEnabled() || !NEIConfig.getConfigValue(ButtonConstants.INITIALS_FIRST)) return null;
        return Initials.compile(Match.context.snapshot(), query);
    }

    public static boolean begins(String text, String query) {
        return text != null && query != null && !query.isEmpty() && Match.beginsRaw(text, query);
    }

    public static boolean contains(String text, String query) {
        return text != null && query != null && !query.isEmpty() && Match.containsRaw(text, query);
    }

    public static boolean matches(String text, String query, boolean prefixOnly) {
        if (text == null || query == null || query.isBlank()) return false;
        String t = text.toLowerCase(Locale.ROOT), q = query.toLowerCase(Locale.ROOT);
        return prefixOnly ? begins(t, q) : contains(t, q);
    }

    public static boolean isAscii(String s) {
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) >= 128) return false;
        return true;
    }
}
