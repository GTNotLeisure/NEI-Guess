<div align="center">
  <img src="./src/main/resources/assets/neiguess/logo.png" width="225" alt="NEI Guess Logo">

  <h1>NEI Guess</h1>
  <h2><em>让 NEI 搜索框像浏览器地址栏一样好用</em></h2>

  <p><a href="./README.md">English</a> · <strong>简体中文</strong></p>

  <p>
    <a href="https://github.com/GTNotLeisure/NEI-Guess/releases/latest"><img src="https://img.shields.io/github/v/release/GTNotLeisure/NEI-Guess?style=for-the-badge&color=orange" alt="最新版本"></a>
    <a href="./LICENSE.txt"><img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" alt="GPLv3"></a>
    <img src="https://img.shields.io/badge/Minecraft-1.7.10-green?style=for-the-badge" alt="Minecraft 1.7.10">
  </p>

  <p>
    <strong>点击搜索框，直接找回收藏、最近搜索和任务需要的物品</strong>
    <br>
    支持拼音搜索、Tab 补全和聊天物品链接
  </p>
</div>

<hr>

## 目录

- [安装与前置](#安装与前置)
- [搜索建议](#搜索建议)
- [拼音、模组与矿辞](#拼音模组与矿辞)
- [聊天链接与图标名称](#聊天链接与图标名称)
- [操作方式](#操作方式)
- [命令](#命令)
- [配置与词库](#配置与词库)
- [开发者集成](#开发者集成)
- [构建](#构建)
- [许可与致谢](#许可与致谢)

<hr>

## 安装与前置

从 [GitHub Releases](https://github.com/GTNotLeisure/NEI-Guess/releases/latest) 下载 JAR，放入 Minecraft 1.7.10 Forge 客户端的 `mods` 目录即可，服务器不需要安装

| 必需前置 | CurseForge | Modrinth |
|---|---|---|
| NotEnoughItems Unofficial (GTNH 2.8+) | [NEI](https://www.curseforge.com/minecraft/mc-mods/notenoughitems-gtnh) | [NEI](https://modrinth.com/mod/notenoughitems-unofficial) |
| GTNHLib | [GTNHLib](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) | [GTNHLib](https://modrinth.com/mod/gtnhlib) |
| UniMixins | [UniMixins](https://www.curseforge.com/minecraft/mc-mods/unimixins) | [UniMixins](https://modrinth.com/mod/unimixins) |

[Better Questing](https://github.com/GTNewHorizons/BetterQuesting) 为可选联动，安装后会在建议中显示最近查看的任务所需物品

> **提示**：NEI Guess 已内置 NeverEnoughCharacters-Rework（`nech`），升级前请删除旧的独立 JAR，原有的 `config/NeverEnoughCharacters.cfg` 和 `pinin/` 下的 Lua 脚本可继续使用

## 搜索建议

打开物品栏，点击 NEI 搜索框或直接输入即可弹出建议面板，面板展开时会自动隐藏下方的物品提示框。首页默认显示 8 条混合来源的建议，翻页可以按来源单独浏览，右键任意条目即可收藏

![搜索框中的收藏、最近搜索和推荐词](./screenshots/zh_CN/suggestions.png)

| 来源 | 默认数量 | 说明 |
|---|---:|---|
| 收藏 | 2 | 手动收藏的搜索词，始终排在最前面 |
| 最近搜索 | 3 | 最近搜索过的词，自动合并 NEI 自带历史 |
| 任务需求 | 3 | 最近查看的未完成 Better Questing 任务所需物品 |
| 常用搜索 | 1 | 搜索次数最多的词 |
| 推荐 | 1 | 从推荐词库中随机选取 |
| 上次选择 | 1 | 再次输入相同词时，优先显示上次点开的物品 |
| 聊天记录 | 0 | 从聊天消息中提取的物品，默认单独分页显示 |

每个来源的显示数量、排序和开关都可以在配置中修改

## 拼音、模组与矿辞

### 拼音搜索

支持全拼和首字母搜索中文物品、模组和矿辞，例如输入 `zs` 匹配「钻石」，输入 `yyny` 匹配「应用能源2」。输入错误时会提示相近名称，例如输入「钻石搞」会建议「钻石镐」。出现灰色补全文字时按 `Tab` 即可接受

![输入 zs 后的拼音匹配结果](./screenshots/zh_CN/search.png)

- 输入 `xian` 会同时匹配「先」和「西安」，输入 `xi'an` 或 `xi’an` 可手动切分音节
- NEI 正则模式下，`^gb` 可以搜到「钢板」「钢板模具」和 `GB Machine`，不会匹配「不锈钢板」。`gb$` 限定结尾，`^gb$` 限定整个名称。全拼 `^gangban`、中文 `^钢板` 和混合输入 `^钢b` 也可用
- 默认通配符模式下请写成 `r/^gb/`。拼音支持首尾锚点和两端的 `.*`，分组、字符集等复杂表达式沿用原生正则匹配
- NEI 选项中的「拼音首字母优先」默认开启，输入 `xshs` 时「小石红石」会排在「小石山」前面，输入 `xs'hs` 可分开 `s` 和 `h`
- 使用 PhonIn 0.2.1，支持全拼、七种双拼布局和大千注音，并沿用 NeverEnoughCharacters-Rework 的模糊音设置
- `@` 和 `$` 触发的语法提示同样支持拼音

### 模组与矿辞

输入 `@` 查看模组候选，输入 `$` 查看矿物词典候选。例如输入 `$ingot`，左侧显示物品名称，右侧显示实际搜索词（如 `$ingotIron`）

![输入 $ingot 查看矿物词典候选](./screenshots/zh_CN/dictionary.png)

- **模组名称**：输入中文模组名会自动转为 `@"Mod Name"`，同时也支持 modid；内置来自 [GTNH-Translations](https://github.com/GTNewHorizons/GTNH-Translations) 的创造标签页中文名，英文客户端也可使用中文搜索模组
- **矿物词典**：输入物品名可找到对应矿辞（如「铜锭」对应 `ingotCopper`），输入「锭」「小撮粉」「致密板」等格雷科技前缀也可直接匹配；显示名称默认取该矿辞的第一个物品
- **搜索纠错**：只有当原始搜索找不到结果时，才会尝试按模组名、矿辞、modid 或相近物品名匹配；原搜索有效时不会改动

兼容 NEI 的普通、通配符、正则、扩展匹配模式及自定义搜索前缀

## 聊天链接与图标名称

### 聊天物品链接

在 **NEI 选项 → 物品栏 → 聊天词条匹配** 中，英文词条（纯 ASCII）默认开启，中文等其他语言词条默认关闭，修改后对新消息生效。例如收到「用 minecraft:coal 和木炭」时，默认只为 `minecraft:coal` 生成链接，开启其他语言词条后「木炭」也会生成链接

支持识别物品名称、`modid:name`、`$矿辞` 和模组名称：

- **悬停**：显示物品提示
- **左键**：打开合成表（矿辞和模组链接会打开物品栏并自动填入搜索词）
- **Ctrl + 左键**：查看用途
- **Alt + 左键**：复制物品 ID
- **Shift + 左键**：保留原版插入文字到聊天框的行为

匹配时优先较长的名称，英文按完整单词匹配，不会覆盖其他模组已注册的点击事件，所有操作均在客户端执行

### 图标名称显示

可在 **NEI 选项 → 物品栏 → 图标名称显示** 中为物品或流体图标叠加名称（默认隐藏，可选仅物品、仅流体或全部显示）。支持调整字体缩放、最小缩放、标签宽度、每行字数、最大行数和描边，长名称会自动缩小或换行，并避开物品数量

![红石搜索结果上叠加的中文名称](./screenshots/zh_CN/labels.png)

## 操作方式

| 操作 | 功能 |
|---|---|
| 左键 / Enter | 搜索当前悬停的候选项（未悬停时 Enter 交由 NEI 处理） |
| 右键 | 收藏或取消收藏 |
| Shift + 右键 | 从搜索历史或聊天记录中删除 |
| 鼠标悬停 | 选中候选项并预览实际搜索词 |
| 标题旁的 `?` | 查看操作说明 |
| Tab | 接受灰色文字补全 |
| Ctrl + Tab | 切换页面或来源筛选 |
| 鼠标滚轮 / PageUp / PageDown | 翻页 |
| ← / → | 搜索框为空时翻页 |
| ↑ / ↓ | 保留 NEI 原有的搜索历史翻阅 |

## 命令

以下命令均在客户端本地执行，不会发送到服务器

| 命令 | 说明 |
|---|---|
| `/neiguess quest` | 查看最近浏览的任务及所需物品 |
| `/neiguess show <modid:name[@meta]>` | 打开指定物品的合成表 |
| `/neiguess fav <词>` | 收藏或取消收藏搜索词 |
| `/neiguess ban <词>` | 屏蔽指定候选词 |
| `/neiguess unban <词\|all>` | 恢复指定或全部被屏蔽的候选词 |
| `/neiguess stats` | 查看统计信息 |
| `/neiguess export` | 导出搜索历史为 CSV（UTF-8 BOM，可直接用 Excel 打开） |
| `/neiguess reload` | 重新加载自定义词库 |

导出的文件保存在 `config/neiguess/export-<时间>.csv`

## 配置与词库

| 路径 | 说明 |
|---|---|
| `config/neiguess/neiguess.cfg` | 主配置文件，也可在模组列表中直接修改 |
| `config/neiguess/history.json` | 搜索历史、收藏、点选和任务浏览记录 |
| `config/neiguess/lexicon/` | 自定义 JSON 词库目录 |

在 `config/neiguess/lexicon/` 中新建 JSON 文件（如 `workshop.json`），执行 `/neiguess reload` 即可生效：

```json
{ "recommend": ["$ingotIron", "$ingotGold"] }
```

| JSON 键名 | 用途 |
|---|---|
| `mods` | 模组名称别名 |
| `ores` | 矿物词典别名 |
| `oreDisplay` | 矿物词典显示模板 |
| `recommend` | 推荐搜索词 |

## 开发者集成

可通过 IMC 消息 `addModAlias`、`addOreAlias`、`addRecommendWord` 添加自定义词条，或调用 `NEIGuessAPI.registerSource` 注册带独立页面的候选来源（内置的收藏、历史、任务来源均基于同一套 API）

### 绑定自定义 GUI 搜索框

在界面的 `initGui()` 中调用 `bindSearchField` 即可为自定义搜索框启用候选面板。选定建议或按 `Tab` 补全后会自动写回输入框，按 `Esc` 收起。若控件在 `setText` 时会自动刷新，可省略 `refreshSearch()`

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

| 场景 | 处理方式 |
|---|---|
| 同一界面有多个搜索框 | 为每个搜索框传入不同的 `id`，`initGui()` 重建时沿用原 `id` 会自动覆盖 |
| 界面未关闭但移除了搜索框 | 调用 `NEIGuessAPI.unbindSearchField(screen, id)` 解绑 |
| 控件隐藏或位于缩放/平移面板内 | `bounds()` 返回屏幕上的实际位置和大小，隐藏时返回 `null` |
| 过滤候选或改写填入的文字 | 重写 `acceptsSuggestion` 或 `suggestionText`（返回 `null` 跳过该项） |
| 输入文字未变但筛选条件变化 | 重写 `suggestionRevision()` 并在条件变化时返回新值以刷新面板 |
| 添加界面专属推荐词 | 全局注册来源，在 `enabled()` 中判断界面是否打开，或配合 `acceptsSuggestion` 限制 |

### 索引与任务跟踪

物品索引（含不同 Meta 变种）在 NEI 工作线程中构建，继续输入时会基于上一次的结果筛选。拼写纠错只比较长度相近的名称并缓存结果，任务推荐会跳过已完成子任务并兼容 Better Questing 的数据同步状态

## 构建

在项目根目录运行 Gradle Wrapper（Windows 使用 `gradlew.bat`）：

```bash
./gradlew assemble
```

构建产物位于 `build/libs/neiguess-<version>.jar`

<hr>

## 许可与致谢

NEI Guess 基于 [GPLv3](./LICENSE.txt) 开源，为社区独立项目，与 NEI 官方无隶属关系

| 项目 | 贡献 | 许可与来源 |
|---|---|---|
| [JEI Guess](https://github.com/Maixr/JEIGuess) | Maixr 的搜索建议设计，移植到 1.7.10 NEI | MIT |
| [NeverEnoughCharacters-Rework](https://github.com/asdflj/NeverEnoughCharacters-Rework) | vfyjxf 与 asdflj 的拼音搜索功能 | [GPLv3](./src/main/resources/META-INF/LICENSE-NeverEnoughCharacters-Rework) |
| [PhonIn](https://github.com/vfyjxf/PhonIn) | 拼音、双拼与注音匹配 | [MIT](./src/main/resources/META-INF/LICENSE-PhonIn) |
| [GTNH-Translations](https://github.com/GTNewHorizons/GTNH-Translations) | 创造模式标签页与格雷科技矿辞前缀中文别名 | [上游仓库](https://github.com/GTNewHorizons/GTNH-Translations) |
