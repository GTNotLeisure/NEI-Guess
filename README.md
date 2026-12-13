<div align="center">
  <img src="./src/main/resources/assets/neiguess/logo.png" width="225" alt="NEI Guess Logo">

  <h1>NEI Guess</h1>
  <h2><em>Search NEI like a browser address bar</em></h2>

  <p><strong>English</strong> · <a href="./README.zh_CN.md">简体中文</a></p>

  <p>
    <a href="https://github.com/GTNotLeisure/NEI-Guess/releases/latest"><img src="https://img.shields.io/github/v/release/GTNotLeisure/NEI-Guess?style=for-the-badge&color=orange" alt="Latest release"></a>
    <a href="./LICENSE.txt"><img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" alt="GPLv3"></a>
    <img src="https://img.shields.io/badge/Minecraft-1.7.10-green?style=for-the-badge" alt="Minecraft 1.7.10">
  </p>

  <p>
    <strong>Click the search box to access favorites, recent searches, and quest items.</strong>
    <br>
    Supports Tab completion, Pinyin search, and clickable item links in chat.
  </p>
</div>

<hr>

## Table of Contents

- [Installation](#installation)
- [Search Suggestions](#search-suggestions)
- [Pinyin and Ore Dictionary](#pinyin-and-ore-dictionary)
- [Chat Links and Icon Labels](#chat-links-and-icon-labels)
- [Controls](#controls)
- [Commands](#commands)
- [Configuration](#configuration)
- [For Addon Developers](#for-addon-developers)
- [Building](#building)
- [Credits and Licenses](#credits-and-licenses)

<hr>

## Installation

Download the JAR from [GitHub Releases](https://github.com/GTNotLeisure/NEI-Guess/releases/latest) and place it in your Minecraft 1.7.10 Forge client's `mods` folder. This is a client-side mod; servers do not need it.

| Required mod | CurseForge | Modrinth |
|---|---|---|
| NotEnoughItems Unofficial (GTNH 2.8+) | [NEI](https://www.curseforge.com/minecraft/mc-mods/notenoughitems-gtnh) | [NEI](https://modrinth.com/mod/notenoughitems-unofficial) |
| GTNHLib | [GTNHLib](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) | [GTNHLib](https://modrinth.com/mod/gtnhlib) |
| UniMixins | [UniMixins](https://www.curseforge.com/minecraft/mc-mods/unimixins) | [UniMixins](https://modrinth.com/mod/unimixins) |

[Better Questing](https://github.com/GTNewHorizons/BetterQuesting) is optional. When installed, NEI Guess suggests items required for recently viewed quests.

> **Note:** NeverEnoughCharacters-Rework (`nech`) is bundled inside NEI Guess. Remove the standalone JAR before upgrading; your existing `config/NeverEnoughCharacters.cfg` and Lua scripts in `pinin/` will continue to work.

## Search Suggestions

Open your inventory and click the NEI search box or start typing to open the suggestion panel. Item tooltips underneath are hidden while the panel is open. Right-click any suggestion to pin it as a favorite, and hover to preview the exact query.

![The mixed page with favorites, recent searches, and a recommended term](./screenshots/en_US/suggestions.png)

The first page shows up to 8 rows across all sources by default. Scroll to view each source on its own page. Quotas, ordering, and enabled sources can all be adjusted in the config.

| Source | Default quota | Description |
|---|---:|---|
| Favorites | 2 | Pinned searches, always shown first |
| Recent | 3 | Search history, merged with NEI's built-in history |
| Quests | 3 | Items needed for unfinished Better Questing tasks |
| Frequent | 1 | Most searched terms |
| Recommendations | 1 | Random pick from the word list |
| Last pick | 1 | The item you clicked last time for the same query |
| Chat | 0 | Items recognized from chat, shown on a separate page by default |

Start typing `diam` and press **Tab** to accept the gray completion. Typos suggest nearby item names. Plain text, wildcards, regular expressions, NEI's extended mode, and custom search prefixes are all supported.

![Typing diam suggests Diamond and filters the NEI item list](./screenshots/en_US/search.png)

## Pinyin and Ore Dictionary

### Mod names and ore entries

Type `@` to browse mods or `$` for ore dictionary entries. Typing `$ingot` lists matching entries with item names on the left and the exact query on the right (such as `$ingotIron`).

![Ore dictionary suggestions for $ingot with the exact query on each row](./screenshots/en_US/dictionary.png)

NEI Guess maps creative tabs and item registrations to mod names and IDs, so Chinese aliases resolve to queries like `@"Applied Energistics 2"` even on an English client. GregTech ore prefixes such as `锭` and `致密板` are also bundled. If your original query already returns results, it is left untouched; fallback matching only runs when a search returns nothing.

### Chinese input

Supports full Pinyin and initials for Chinese item, mod, and ore names (for example, `yyny` matches `应用能源`). Prefix hints (`@`, `$`) also support Pinyin. Powered by PhonIn 0.2.1, it supports seven Shuangpin layouts, Daqian Zhuyin, and existing fuzzy pronunciation settings.

- In NEI regex mode, `^gb` finds `钢板`, `钢板模具` and `GB Machine` and excludes `不锈钢板`. Use `gb$` for a suffix or `^gb$` for a whole name. Full Pinyin (`^gangban`), Chinese (`^钢板`) and mixed input (`^钢b`) also work.
- In the default wildcard mode, type `r/^gb/`. Pinyin supports anchors and `.*` at either edge. NEI handles more complex expressions such as groups and character classes with its native regex engine.
- `xian` matches both `先` and `西安`; use `xi'an` or `xi’an` to force a syllable break.
- Initials take priority by default (`xshs` ranks `小石红石` ahead of `小石山`); type `xs'hs` to separate `s` and `h`.
- Shuangpin initials use the first key of each syllable in the selected layout, including zero-initial syllables.

## Chat Links and Icon Labels

### Chat links

Under **NEI Options → Inventory → Chat Term Matching**, ASCII terms are enabled by default and **Other Language Terms** is off by default. Changes apply to new messages. For example, `minecraft:coal` is linked by default in a message containing both `minecraft:coal` and `木炭`; enabling other languages links `木炭` as well.

| Action on an item link | Result |
|---|---|
| Hover | Show tooltip |
| Click | Open recipes |
| Ctrl + click | Show uses |
| Alt + click | Copy item ID |
| Shift + click | Insert text into chat |

Mod and ore links open the inventory with the corresponding search filled in. Matching favors longer names, respects English word boundaries, and preserves existing click events from other mods. All actions run locally on the client.

### Icon labels

Under **NEI Options → Inventory → Icon Name Overlay**, you can display names directly on items, fluids, or both (off by default). Font scale, minimum scale, width, line limits, and outlines are configurable; long names shrink or wrap automatically without covering stack counts.

![Redstone search results with names overlaid on the item icons](./screenshots/en_US/labels.png)

## Controls

| Input | Action |
|---|---|
| Left-click or Enter | Search the hovered suggestion (otherwise Enter is handled by NEI) |
| Right-click | Add or remove favorite |
| Shift + right-click | Remove entry from search or chat history |
| Hover | Select row and preview its query |
| `?` in header | Show help |
| Tab | Accept gray completion |
| Ctrl + Tab | Switch pages or source filters |
| Mouse wheel / Page Up / Page Down | Change pages |
| Left / Right | Change pages when the search field is empty |
| Up / Down | Browse NEI search history |

## Commands

All commands run locally on the client.

| Command | Description |
|---|---|
| `/neiguess quest` | Show recently viewed quests and required items |
| `/neiguess show <modid:name[@meta]>` | Open an item's recipes |
| `/neiguess fav <term>` | Add or remove a favorite |
| `/neiguess ban <term>` | Hide a suggestion |
| `/neiguess unban <term\|all>` | Restore one or all hidden terms |
| `/neiguess stats` | View statistics |
| `/neiguess export` | Export search history to a UTF-8 CSV (with BOM for Excel) |
| `/neiguess reload` | Reload custom word lists |

## Configuration

| Path | Description |
|---|---|
| `config/neiguess/neiguess.cfg` | Main config, also editable from the Mods menu |
| `config/neiguess/history.json` | Search history, favorites, picks, and recent quests |
| `config/neiguess/lexicon/` | Custom JSON word lists |
| `config/neiguess/export-<timestamp>.csv` | Exported search history |

Add a JSON file such as `workshop.json` in `config/neiguess/lexicon/` and run `/neiguess reload` to apply without restarting:

```json
{ "recommend": ["$ingotIron", "$ingotGold"] }
```

| JSON key | Purpose |
|---|---|
| `mods` | Mod aliases |
| `ores` | Ore dictionary aliases |
| `oreDisplay` | Display templates for ore prefixes |
| `recommend` | Recommended searches |

## For Addon Developers

Send IMC messages (`addModAlias`, `addOreAlias`, `addRecommendWord`) to add entries, or call `NEIGuessAPI.registerSource` to add a new suggestion source with its own page. Built-in favorites, history, and quests use the same API.

### Bind a search field

Call `bindSearchField` in your screen's `initGui()`. Selecting a suggestion or pressing `Tab` writes back to your field, and `Esc` closes the panel. Omit `refreshSearch()` if your widget refreshes automatically in `setText`.

```java
import java.awt.Rectangle;

import com.hfstudio.neiguess.api.ISuggestionField;
import com.hfstudio.neiguess.api.NEIGuessAPI;
```

```java
NEIGuessAPI.bindSearchField(this, "search", new ISuggestionField() {
    @Override
    public String text() {
        return searchBox.getText();
    }

    @Override
    public void setText(String text) {
        searchBox.setText(text);
        searchBox.setCursorPositionEnd();
        refreshSearch();
    }

    @Override
    public boolean isFocused() {
        return searchBox.isFocused();
    }

    @Override
    public Rectangle bounds() {
        return searchBox.getVisible()
            ? new Rectangle(searchBox.xPosition, searchBox.yPosition, searchBox.width, searchBox.height)
            : null;
    }
});
```

| Scenario | Approach |
|---|---|
| Multiple fields on one screen | Use distinct IDs; reusing the same ID in `initGui()` replaces the previous binding |
| Removing a field while the screen is open | Call `NEIGuessAPI.unbindSearchField(screen, id)` |
| Hidden, scaled, or translated field | Return its on-screen coordinates and size from `bounds()`, or `null` when hidden |
| Filter or rewrite suggestions | Override `acceptsSuggestion` or `suggestionText` (return `null` to skip a row) |
| Filters change without text changing | Override `suggestionRevision()` and return a new value to refresh |
| Screen-specific sources | Register globally and gate with `enabled()` or `acceptsSuggestion` |

### Indexing and quests

Item variants (including metadata) are indexed on NEI's worker thread, and further typing narrows down previous matches. Typo checks compare similarly sized names and cache lookups. Quest suggestions skip completed subtasks and handle Better Questing sync states.

## Building

Run the Gradle wrapper from the project root (`gradlew.bat` on Windows):

```bash
./gradlew assemble
```

The built JAR is placed at `build/libs/neiguess-<version>.jar`.

<hr>

## Credits and Licenses

NEI Guess is licensed under [GPLv3](./LICENSE.txt). It is an independent project with no affiliation to the NEI team.

| Project | Contribution | License or source |
|---|---|---|
| [JEI Guess](https://github.com/Maixr/JEIGuess) | Maixr's search suggestion design, ported to 1.7.10 NEI | MIT |
| [NeverEnoughCharacters-Rework](https://github.com/asdflj/NeverEnoughCharacters-Rework) | Pinyin search by vfyjxf and asdflj | [GPLv3](./src/main/resources/META-INF/LICENSE-NeverEnoughCharacters-Rework) |
| [PhonIn](https://github.com/vfyjxf/PhonIn) | Pinyin, Shuangpin, and Zhuyin matching | [MIT](./src/main/resources/META-INF/LICENSE-PhonIn) |
| [GTNH-Translations](https://github.com/GTNewHorizons/GTNH-Translations) | Chinese aliases for creative tabs and GregTech ore prefixes | [Upstream repository](https://github.com/GTNewHorizons/GTNH-Translations) |
