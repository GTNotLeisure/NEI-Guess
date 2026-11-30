package com.hfstudio.neiguess.config;

import codechicken.nei.NEIClientConfig;
import codechicken.nei.api.API;
import codechicken.nei.config.OptionToggleButton;

public class ChatMatchConfig {

    private static final String ENGLISH = "inventory.chatMatching.english";
    private static final String OTHER_LANGUAGES = "inventory.chatMatching.otherLanguages";

    private ChatMatchConfig() {}

    public static void register() {
        addToggle(ENGLISH, true);
        addToggle(OTHER_LANGUAGES, false);
    }

    private static void addToggle(String path, boolean defaultEnabled) {
        NEIClientConfig.getSetting(path)
            .getBooleanValue(defaultEnabled);
        API.addOption(new OptionToggleButton(path, true));
    }

    public static boolean englishEnabled() {
        return NEIClientConfig.getBooleanSetting(ENGLISH);
    }

    public static boolean otherLanguagesEnabled() {
        return NEIClientConfig.getBooleanSetting(OTHER_LANGUAGES);
    }
}
