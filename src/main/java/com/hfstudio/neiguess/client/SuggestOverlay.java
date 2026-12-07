package com.hfstudio.neiguess.client;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.GuiScreenEvent;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import com.asdflj.nech.utils.Match;
import com.hfstudio.neiguess.NEIGuess;
import com.hfstudio.neiguess.api.ISuggestionField;
import com.hfstudio.neiguess.api.Suggestion;
import com.hfstudio.neiguess.client.input.ISuggestionFieldAccess;
import com.hfstudio.neiguess.client.input.OverlayKeyBindings;
import com.hfstudio.neiguess.client.input.PointerCapture;
import com.hfstudio.neiguess.client.overlay.SuggestionPanelTheme;
import com.hfstudio.neiguess.client.search.ClientSearchAliases;
import com.hfstudio.neiguess.config.ModConfig;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIClientConfig;
import codechicken.nei.guihook.IContainerDrawHandler;
import codechicken.nei.guihook.IContainerInputHandler;
import codechicken.nei.guihook.IContainerObjectHandler;
import codechicken.nei.guihook.IContainerTooltipHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class SuggestOverlay
    implements IContainerDrawHandler, IContainerInputHandler, IContainerObjectHandler, IContainerTooltipHandler {

    public static final SuggestOverlay INSTANCE = new SuggestOverlay();

    private static final int LINE_H = 12;
    private static final int PAD = 3;
    private static final int BOTTOM_PAD = 1;
    private static final int HEADER_H = 10;
    private static final long AUTO_FOCUS_WINDOW_MS = 400L;
    private static final String NONE = "\u0000";

    private List<SuggestionEngine.Page> pages = new ArrayList<>();
    private List<Suggestion> searchItems = new ArrayList<>();
    private Suggestion.Source filter = null;
    private int page = 0;
    private String lastInput = NONE;
    private long lastSearchRevision = -1;
    private long lastAliasRevision = -1;
    private long lastFieldRevision;
    private int lastItemGeneration = -1;
    private String completion = "";
    private boolean ghostDrawn;
    private boolean visible = false;
    private boolean rowsDrawn;
    private int px, py, pw, ph, rowTop;
    private int chipX, chipW, helpX;
    private boolean helpHovered = false;
    private final PointerCapture<GuiScreen> pointerCapture = new PointerCapture<>();

    private GuiScreen trackedGui;
    private ISuggestionField externalField;
    private Rectangle renderedFieldBounds;
    private int externalRows;
    private long guiOpenedAt;
    private boolean wasFocused = false;
    private boolean activated = false;
    private boolean clickedSearch = false;
    private String focusText = "";

    private SuggestOverlay() {}

    private int rows() {
        return externalField == null ? ModConfig.panel.rowsPerPage : externalRows;
    }

    private List<Suggestion> current() {
        if (pages.isEmpty()) return new ArrayList<>();
        return pages.get(Math.max(0, Math.min(page, pages.size() - 1)))
            .items();
    }

    private String currentLabel() {
        if (pages.isEmpty()) return "";
        return pages.get(Math.max(0, Math.min(page, pages.size() - 1)))
            .label();
    }

    private void hide() {
        visible = false;
        rowsDrawn = false;
        lastInput = NONE;
        completion = "";
        helpHovered = false;
    }

    private void rebuild(String input, boolean force) {
        long revision = Match.revision();
        long aliasRevision = ClientSearchAliases.INSTANCE.revision();
        int itemGeneration = ItemIndexes.generation();
        ISuggestionField field = externalField;
        long fieldRevision = field == null ? 0 : field.suggestionRevision();
        if (!force && input.equals(lastInput)
            && lastSearchRevision == revision
            && lastAliasRevision == aliasRevision
            && lastFieldRevision == fieldRevision
            && lastItemGeneration == itemGeneration) return;
        if (!input.equals(lastInput)) {
            page = 0;
            if (input.isBlank()) filter = null;
        }
        lastInput = input;
        lastSearchRevision = revision;
        lastAliasRevision = aliasRevision;
        lastItemGeneration = itemGeneration;
        lastFieldRevision = fieldRevision;
        Predicate<Suggestion> scope = field == null ? null : field::acceptsSuggestion;
        try {
            if (input.isBlank()) {
                pages = SuggestionEngine.browsePages(rows(), scope);
                searchItems = new ArrayList<>();
            } else {
                searchItems = SuggestionEngine.filter(input, 64, scope);
                pages = chunkSearch();
            }
        } catch (Throwable t) {
            pages = new ArrayList<>();
            searchItems = new ArrayList<>();
            NEIGuess.LOG.warn("Building suggestions failed", t);
        }
        rowsDrawn = false;
        completion = computeCompletion(input);
        if (page >= pages.size()) page = 0;
    }

    private List<SuggestionEngine.Page> chunkSearch() {
        List<Suggestion> list = new ArrayList<>();
        for (Suggestion s : searchItems) if (filter == null || s.source() == filter) list.add(s);
        List<SuggestionEngine.Page> out = new ArrayList<>();
        int rows = rows();
        int total = (list.size() + rows - 1) / rows;
        String label = NEIGuess.tr("page.search");
        for (int i = 0; i < total; i++) {
            List<Suggestion> chunk = new ArrayList<>(list.subList(i * rows, Math.min((i + 1) * rows, list.size())));
            out.add(new SuggestionEngine.Page(total > 1 ? label + " " + (i + 1) + "/" + total : label, chunk));
        }
        return out;
    }

    private boolean cycleFilter() {
        List<Suggestion.Source> present = SuggestionEngine.sourcesOf(searchItems);
        if (present.isEmpty() && filter == null) return false;
        int idx = filter == null ? -1 : present.indexOf(filter);
        filter = idx + 1 >= present.size() ? null : present.get(idx + 1);
        page = 0;
        pages = chunkSearch();
        completion = computeCompletion(lastInput);
        rowsDrawn = false;
        return true;
    }

    private static String filterName(Suggestion.Source s) {
        if (s == null) return NEIGuess.tr("filter.all");
        return switch (s) {
            case PLAIN -> NEIGuess.tr("filter.item");
            case EXTERNAL -> NEIGuess.tr("filter.external");
            default -> s.label();
        };
    }

    private boolean turnPage(int delta) {
        int n = pages.size();
        if (n <= 1) return false;
        page = ((page + delta) % n + n) % n;
        rowsDrawn = false;
        return true;
    }

    private String computeCompletion(String input) {
        if (externalField != null || input.isBlank() || !ModConfig.panel.ghostText) return "";
        String key = input.toLowerCase(Locale.ROOT);
        for (SuggestionEngine.Page resultPage : pages) {
            for (Suggestion suggestion : resultPage.items()) {
                String display = suggestion.display();
                if (extendsInput(display, input, key)) return display;
            }
        }
        return "";
    }

    private static boolean extendsInput(String display, String input, String lowerInput) {
        return display.length() > input.length() && display.toLowerCase(Locale.ROOT)
            .startsWith(lowerInput);
    }

    private static String fit(FontRenderer font, String text, int maxWidth) {
        if (text == null || maxWidth <= 0) return "";
        if (font.getStringWidth(text) <= maxWidth) return text;
        String ellipsis = "…";
        return font.trimStringToWidth(text, maxWidth - font.getStringWidth(ellipsis)) + ellipsis;
    }

    void updateScreen() {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        if (trackedGui != screen) track(null, null);
        if (screen == null) pointerCapture.clear();
    }

    private void track(GuiScreen screen, ISuggestionField field) {
        if (screen == trackedGui && field == externalField) return;
        if (field != null || externalField != null) {
            page = 0;
            filter = null;
        }
        hide();
        trackedGui = screen;
        externalField = field;
        renderedFieldBounds = null;
        externalRows = 0;
        guiOpenedAt = System.currentTimeMillis();
        activated = false;
        wasFocused = false;
        clickedSearch = false;
        focusText = "";
    }

    private static ISuggestionField focusedField(GuiScreen screen) {
        if (screen != Minecraft.getMinecraft().currentScreen || !(screen instanceof ISuggestionFieldAccess access)) {
            return null;
        }
        ISuggestionField field = access.neiguess$focusedField();
        return field != null && !NeiBridge.isSearchFocused() ? field : null;
    }

    private static String fieldText(ISuggestionField field) {
        return Objects.toString(field.text(), "");
    }

    private boolean isCurrentPanel(GuiScreen screen) {
        return ownsPanel(screen) && matchesRenderedField();
    }

    private boolean ownsPanel(GuiScreen screen) {
        if (!visible || !ModConfig.panel.enabled
            || screen != trackedGui
            || screen != Minecraft.getMinecraft().currentScreen) return false;
        return externalField == null ? NeiBridge.isSearchFocused() : focusedField(screen) == externalField;
    }

    private boolean matchesRenderedField() {
        if (externalField == null) return lastInput.equals(NeiBridge.text());
        return lastInput.equals(fieldText(externalField))
            && Objects.equals(renderedFieldBounds, externalField.bounds());
    }

    @Override
    public void onPreDraw(GuiContainer gui) {
        if (focusedField(gui) != null) return;
        track(gui, null);
        boolean focused = NeiBridge.isSearchFocused();
        String text = NeiBridge.text();
        if (focused && !wasFocused) {
            boolean auto = System.currentTimeMillis() - guiOpenedAt < AUTO_FOCUS_WINDOW_MS;
            activated = clickedSearch || !auto || ModConfig.panel.showOnAutoFocus;
            focusText = text;
        } else if (focused && !activated && !text.equals(focusText)) {
            activated = true;
        } else if (!focused && wasFocused) {
            activated = false;
            if (!text.isBlank()) SearchHistoryStore.get()
                .recordSearch(text);
        }
        clickedSearch = false;
        wasFocused = focused;
    }

    @Override
    public void renderObjects(GuiContainer gui, int mousex, int mousey) {}

    @Override
    public void postRenderObjects(GuiContainer gui, int mx, int my) {
        if (focusedField(gui) != null) return;
        if (!NeiBridge.isSearchFocused()) {
            hide();
            return;
        }
        renderPanel(gui, mx, my, NeiBridge.text(), null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onScreenDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        GuiScreen screen = event.gui;
        ISuggestionField field = focusedField(screen);
        if (field == null) {
            if (externalField != null && screen == trackedGui) track(screen, null);
            return;
        }
        if (screen == trackedGui && externalField == null && wasFocused) {
            String previous = NeiBridge.text();
            if (!previous.isBlank()) SearchHistoryStore.get()
                .recordSearch(previous);
        }
        track(screen, field);
        String input = fieldText(field);
        if (!wasFocused || !input.equals(focusText)) activated = true;
        wasFocused = true;
        Rectangle bounds = field.bounds();
        if (bounds == null || bounds.isEmpty()) {
            hide();
            return;
        }
        int above = bounds.y - 5;
        int below = screen.height - bounds.y - bounds.height - 5;
        int rowSpace = Math.max(above, below) - PAD - BOTTOM_PAD - HEADER_H;
        if (rowSpace < LINE_H) {
            hide();
            return;
        }
        int fit = Math.min(ModConfig.panel.rowsPerPage, rowSpace / LINE_H);
        if (fit != externalRows) {
            externalRows = fit;
            lastInput = NONE;
        }
        renderedFieldBounds = new Rectangle(bounds);
        renderPanel(screen, event.mouseX, event.mouseY, input, renderedFieldBounds);
    }

    private void renderPanel(GuiScreen gui, int mx, int my, String input, Rectangle bounds) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!ModConfig.panel.enabled || !activated || bounds == null && mc.thePlayer == null) {
            hide();
            return;
        }
        rebuild(input, false);
        FontRenderer font = mc.fontRenderer;

        if (bounds != null) GL11
            .glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0, 250);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        try {
            ghostDrawn = bounds == null && !completion.isEmpty() && drawGhost(font, input);
            List<Suggestion> vis = current();
            visible = true;
            drawPanel(gui, font, vis, input, mx, my, bounds);
            rowsDrawn = true;
            if (bounds != null && !helpHovered) {
                int row = rowAt(mx, my);
                if (row >= 0) {
                    String preview = queryPreview(vis.get(row));
                    if (preview != null) drawPanelTip(gui, font, mx, my, List.of(preview));
                }
            }
        } finally {
            GL11.glPopMatrix();
            if (bounds != null) GL11.glPopAttrib();
            else GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
    }

    private void drawPanel(GuiScreen gui, FontRenderer font, List<Suggestion> vis, String input, int mx, int my,
        Rectangle bounds) {
        String head = "NEI Guess" + (pages.size() > 1 ? " " + (page + 1) + "/" + pages.size() : "");
        String chip = "[" + (input.isBlank() ? currentLabel() : filterName(filter)) + "]";
        int w = Math.max(
            ModConfig.panel.panelWidth,
            PAD * 4 + font.getStringWidth(head) + 6 + font.getStringWidth(chip) + 6 + font.getStringWidth("?") + 6);
        if (vis.isEmpty()) w = Math.max(w, PAD * 2 + font.getStringWidth(NEIGuess.tr("panel.empty")));
        for (Suggestion s : vis) {
            String tag = s.label()
                .isEmpty() ? "" : "[" + s.label() + "] ";
            int badge = s.badge()
                .isEmpty() || s.badgeOnHover() ? 0 : font.getStringWidth(s.badge()) + 4;
            w = Math.max(w, PAD * 2 + font.getStringWidth(tag) + font.getStringWidth(s.display()) + badge + 10);
        }
        int h = Math.max(1, vis.size()) * LINE_H + PAD + BOTTOM_PAD + HEADER_H;

        GuiTextField inputBox = bounds == null ? NeiBridge.innerBox() : null;
        if (bounds != null) {
            w = Math.min(Math.max(w, bounds.width), Math.max(1, gui.width - 4));
            px = Math.max(2, Math.min(bounds.x, gui.width - w - 2));
            int below = bounds.y + bounds.height + 3;
            int above = bounds.y - h - 3;
            py = below + h <= gui.height - 2 ? below : above;
        } else if (inputBox != null) {
            w = Math.max(w, inputBox.width);
            px = inputBox.xPosition;
            py = inputBox.yPosition - h - 3;
            if (py < 2) py = inputBox.yPosition + inputBox.height + 3;
        } else {
            px = (gui.width - w) / 2;
            py = gui.height - h - 40;
        }
        pw = w;
        ph = h;
        rowTop = py + PAD + HEADER_H;

        int hovered = -1;
        if (ModConfig.panel.hoverSelects && inside(mx, my)) {
            int local = Math.floorDiv(my - rowTop, LINE_H);
            if (local >= 0 && local < vis.size()) hovered = local;
        }

        SuggestionPanelTheme.drawFrame(px, py, w, h);
        SuggestionPanelTheme.drawHeader(px, py, w, rowTop);
        int cy = py + PAD;
        int cx = px + PAD;
        font.drawString(head, cx, cy, SuggestionPanelTheme.TEXT);
        cx += font.getStringWidth(head) + 6;
        chipX = cx;
        chipW = font.getStringWidth(chip);
        boolean chipHover = headerControlContains(mx, my, chipX - 2, chipW + 4);
        SuggestionPanelTheme.drawControl(chipX - 2, cy - 1, chipW + 4, HEADER_H, chipHover);
        font.drawString(chip, chipX, cy, chipHover ? SuggestionPanelTheme.HOVER_TEXT : SuggestionPanelTheme.TEXT);
        helpX = px + w - PAD - font.getStringWidth("?");
        helpHovered = headerControlContains(mx, my, helpX - 2, font.getStringWidth("?") + 4);
        SuggestionPanelTheme.drawControl(helpX - 2, cy - 1, font.getStringWidth("?") + 4, HEADER_H, helpHovered);
        font.drawString(
            "?",
            helpX,
            cy,
            helpHovered ? SuggestionPanelTheme.HOVER_TEXT : SuggestionPanelTheme.MUTED_TEXT);

        int y = rowTop;
        if (vis.isEmpty())
            font.drawString(NEIGuess.tr("panel.empty"), px + PAD, y + 2, SuggestionPanelTheme.MUTED_TEXT);
        int nameRight = px + w - PAD - 2;
        for (int i = 0; i < vis.size(); i++) {
            Suggestion s = vis.get(i);
            boolean sel = i == hovered;
            if (sel) SuggestionPanelTheme.drawSelection(px + 1, y, w - 2, LINE_H);
            int textX = px + PAD;
            if (!s.label()
                .isEmpty()) {
                String tag = "[" + s.label() + "]";
                font.drawString(tag, textX, y + 2, SuggestionPanelTheme.labelColor(s.color()));
                textX += font.getStringWidth(tag) + 3;
            }
            boolean showBadge = !s.badge()
                .isEmpty() && (!s.badgeOnHover() || sel);
            int badgeW = showBadge ? font.getStringWidth(s.badge()) + 4 : 0;
            String name = fit(font, s.display(), nameRight - textX - badgeW);
            font.drawString(name, textX, y + 2, sel ? SuggestionPanelTheme.SELECTED_TEXT : SuggestionPanelTheme.TEXT);
            if (showBadge) font.drawString(
                s.badge(),
                nameRight - font.getStringWidth(s.badge()),
                y + 2,
                SuggestionPanelTheme.MUTED_TEXT);
            y += LINE_H;
        }
        if (helpHovered) drawHelp(gui, font, mx, my);
    }

    private void drawHelp(GuiScreen gui, FontRenderer font, int mx, int my) {
        List<String> lines = List.of(
            NEIGuess.tr("help.search"),
            NEIGuess.tr("help.favorite"),
            NEIGuess.tr("help.forget"),
            NEIGuess.tr("help.page.wheel"),
            NEIGuess.tr("help.page.keys"),
            NEIGuess.tr(externalField == null ? "help.complete.inline" : "help.complete.currentPage"),
            NEIGuess.tr("help.filter"),
            NEIGuess.tr(externalField == null ? "help.history" : "help.dismiss"));
        drawPanelTip(gui, font, mx, my, lines);
    }

    private void drawPanelTip(GuiScreen gui, FontRenderer font, int mx, int my, List<String> lines) {
        int w = 0;
        for (String s : lines) w = Math.max(w, font.getStringWidth(s));
        w = Math.min(w + PAD * 2 + 2, gui.width - 4);
        int h = lines.size() * (LINE_H - 2) + PAD * 2 + 2;
        int x = Math.max(2, Math.min(mx + 8, gui.width - w - 2));
        int y = Math.max(2, Math.min(my + 8, gui.height - h - 2));
        SuggestionPanelTheme.drawFrame(x, y, w, h);
        int ty = y + PAD + 1;
        for (String s : lines) {
            font.drawString(fit(font, s, w - PAD * 2), x + PAD, ty, SuggestionPanelTheme.TEXT);
            ty += LINE_H - 2;
        }
    }

    private boolean drawGhost(FontRenderer font, String input) {
        GuiTextField box = NeiBridge.innerBox();
        if (box == null || box.getCursorPosition() != input.length()) return false;
        String rest = completion.substring(input.length());
        int x = box.xPosition + 4 + font.getStringWidth(input);
        if (x + font.getStringWidth(rest) > box.xPosition + box.width - 4) return false;
        int y = box.yPosition + (box.height - 8) / 2;
        font.drawString(rest, x, y, SuggestionPanelTheme.SUBTLE_TEXT);
        return true;
    }

    @Override
    public void renderSlotUnderlay(GuiContainer gui, Slot slot) {}

    @Override
    public void renderSlotOverlay(GuiContainer gui, Slot slot) {}

    private boolean inside(int mx, int my) {
        return mx >= px - 1 && mx <= px + pw + 1 && my >= py - 1 && my <= py + ph + 1;
    }

    private boolean headerControlContains(int mx, int my, int x, int width) {
        return mx >= x && mx < x + width && my >= py + PAD - 1 && my < rowTop - 1;
    }

    private boolean rowsAreCurrent() {
        return rowsDrawn && (externalField == null || externalField.suggestionRevision() == lastFieldRevision);
    }

    private int rowAt(int mx, int my) {
        if (!visible || !rowsAreCurrent() || !inside(mx, my)) return -1;
        int local = Math.floorDiv(my - rowTop, LINE_H);
        return local >= 0 && local < current().size() ? local : -1;
    }

    private boolean apply(Suggestion s) {
        ISuggestionField field = externalField;
        if (field != null) {
            String value = field.suggestionText(s);
            if (value == null) return false;
            field.setText(value);
            page = 0;
            filter = null;
            hide();
            if (ModConfig.panel.closeAfterApply) dismissExternal(field);
            return true;
        }
        String q = SuggestionEngine.fixQuery(s.query());
        NeiBridge.setText(q);
        SearchHistoryStore.get()
            .record(q);
        page = 0;
        filter = null;
        hide();
        if (ModConfig.panel.closeAfterApply) {
            focusText = q;
            NeiBridge.setFocus(false);
        } else {
            NeiBridge.setFocus(true);
            focusText = q;
        }
        return true;
    }

    private void dismissExternal(ISuggestionField field) {
        activated = false;
        focusText = fieldText(field);
        hide();
    }

    public boolean handleMouseInput(GuiScreen screen, int mx, int my, int button, boolean pressed, int wheel) {
        /*
         * A fresh press replaces a capture whose release was handled outside this hook.
         */
        if (button >= 0) {
            boolean wasCaptured = pointerCapture.release(button);
            if (!pressed) return wasCaptured;
        }
        boolean captured = pointerCapture.ownedBy(screen);
        boolean overPanel = ownsPanel(screen) && inside(mx, my);
        if (button >= 0 && pressed && (captured || overPanel)) {
            // Capture before an action changes the panel's visibility or bounds.
            pointerCapture.press(screen, button);
            if (overPanel) clickPanel(mx, my, button);
            return true;
        }
        if (captured) return true;
        if (overPanel && wheel != 0) {
            if (matchesRenderedField()) turnPage(wheel > 0 ? -1 : 1);
            return true;
        }
        if (button == 0 && pressed
            && externalField != null
            && screen == trackedGui
            && focusedField(screen) == externalField) {
            Rectangle bounds = externalField.bounds();
            if (bounds != null && bounds.contains(mx, my)) activated = true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(GuiContainer gui, int mx, int my, int button) {
        return externalField == null && ownsPanel(gui) && inside(mx, my) && clickPanel(mx, my, button);
    }

    private boolean clickPanel(int mx, int my, int button) {
        if (!matchesRenderedField() || !rowsAreCurrent()) return true;
        if (externalField == null) NeiBridge.setFocus(true);
        if (headerControlContains(mx, my, helpX - 2, Minecraft.getMinecraft().fontRenderer.getStringWidth("?") + 4))
            return true;
        if (headerControlContains(mx, my, chipX - 2, chipW + 4)) {
            String text = externalField == null ? NeiBridge.text() : fieldText(externalField);
            if (text.isBlank()) turnPage(1);
            else cycleFilter();
            return true;
        }
        int idx = rowAt(mx, my);
        if (idx < 0) return true;
        Suggestion s = current().get(idx);
        if (button == 0) {
            apply(s);
        } else if (button == 1) {
            SearchHistoryStore store = SearchHistoryStore.get();
            if (GuiScreen.isShiftKeyDown()) store.forget(s.display());
            else store.toggleFavorite(s.display());
            rebuild(lastInput, true);
        }
        return true;
    }

    @Override
    public void onMouseClicked(GuiContainer gui, int mx, int my, int button) {
        if (NeiBridge.isSearchVisible() && NeiBridge.searchContains(mx, my)) {
            track(gui, null);
            activated = true;
            clickedSearch = true;
            return;
        }
        if (focusedField(gui) != null || visible && inside(mx, my)) return;
        if (button == 0 || button == 1) recordPick(mx, my);
    }

    private static void recordPick(int mx, int my) {
        String query = NeiBridge.text();
        if (query.isBlank() || !NeiBridge.isSearchVisible()) return;
        ItemStack stack = NeiBridge.panelStackAt(mx, my);
        String key = ItemIndexes.keyOf(stack);
        if (key == null) return;
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
        SearchHistoryStore.get()
            .recordPick(query, key, name);
    }

    @Override
    public void onMouseUp(GuiContainer gui, int mx, int my, int button) {}

    @Override
    public boolean mouseScrolled(GuiContainer gui, int mx, int my, int scrolled) {
        if (externalField != null || !isCurrentPanel(gui) || !inside(mx, my) || pages.size() <= 1) return false;
        turnPage(scrolled > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void onMouseScrolled(GuiContainer gui, int mx, int my, int scrolled) {}

    @Override
    public void onMouseDragged(GuiContainer gui, int mx, int my, int button, long heldTime) {}

    @Override
    public boolean keyTyped(GuiContainer gui, char keyChar, int key) {
        // IME commits have no physical key and must reach the native text field.
        if (key == Keyboard.KEY_NONE) return false;
        if (focusedField(gui) != null || !NeiBridge.isSearchFocused()) return false;
        String input = NeiBridge.text();
        return handleKey(key, input, null, externalField == null && isCurrentPanel(gui));
    }

    public boolean handleExternalKey(GuiScreen screen, int key) {
        if (key == Keyboard.KEY_NONE || externalField == null || !ownsPanel(screen)) return false;
        if (key == Keyboard.KEY_ESCAPE) {
            dismissExternal(externalField);
            return true;
        }
        return matchesRenderedField() && handleKey(key, lastInput, externalField, true);
    }

    private boolean handleKey(int key, String input, ISuggestionField field, boolean panelOpen) {
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) {
            if (panelOpen && ModConfig.panel.hoverSelects) {
                Point mouse = GuiDraw.getMousePosition();
                int row = rowAt(mouse.x, mouse.y);
                if (row >= 0) return apply(current().get(row));
            }
            if (field == null && !input.isBlank()) SearchHistoryStore.get()
                .recordSearch(input);
            return false;
        }
        if (!panelOpen) return false;
        if (key == Keyboard.KEY_TAB) {
            if (GuiScreen.isCtrlKeyDown()) return input.isBlank() ? turnPage(1) : cycleFilter();
            return !input.isBlank() && ModConfig.panel.ghostText && acceptCompletion(field, input);
        }
        int offset = OverlayKeyBindings.pagingOffset(key, ModConfig.panel.pagingKeys);
        if (offset != 0) {
            boolean arrow = key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT;
            if (arrow && !input.isBlank() && ModConfig.panel.pagingNeedsEmptyInput) return false;
            return turnPage(offset);
        }
        return false;
    }

    private boolean acceptCompletion(ISuggestionField field, String input) {
        if (!rowsAreCurrent()) return false;
        if (field == null) {
            GuiTextField box = NeiBridge.innerBox();
            if (!ghostDrawn || box == null || box.getCursorPosition() != input.length()) return false;
            NeiBridge.setText(completion);
            focusText = completion;
            return true;
        }
        String lowerInput = input.toLowerCase(Locale.ROOT);
        for (Suggestion suggestion : current()) {
            String value = field.suggestionText(suggestion);
            if (value == null || value.equals(input)) continue;
            if (!extendsInput(suggestion.display(), input, lowerInput) && !extendsInput(value, input, lowerInput))
                continue;
            field.setText(value);
            focusText = fieldText(field);
            return true;
        }
        return false;
    }

    @Override
    public void onKeyTyped(GuiContainer gui, char keyChar, int key) {
        if (focusedField(gui) != null || NeiBridge.isSearchFocused()) return;
        try {
            if (key != NEIClientConfig.getKeyBinding("gui.recipe") && key != NEIClientConfig.getKeyBinding("gui.usage"))
                return;
            Point p = GuiDraw.getMousePosition();
            recordPick(p.x, p.y);
        } catch (Throwable ignored) {}
    }

    @Override
    public List<String> handleTooltip(GuiContainer gui, int mx, int my, List<String> currenttip) {
        if (!shouldHideTooltipAt(mx, my)) return currenttip;
        List<String> out = new ArrayList<>();
        int idx = externalField == null && !helpHovered ? rowAt(mx, my) : -1;
        if (idx >= 0) {
            String preview = queryPreview(current().get(idx));
            if (preview != null) out.add(preview);
        }
        return out;
    }

    private String queryPreview(Suggestion row) {
        String value = externalField == null ? row.query() : externalField.suggestionText(row);
        if (value == null || value.equals(row.display())) return null;
        return EnumChatFormatting.GRAY + NEIGuess.tr("tooltip.query", EnumChatFormatting.WHITE + value);
    }

    @Override
    public List<String> handleItemTooltip(GuiContainer gui, ItemStack stack, int mx, int my, List<String> currenttip) {
        return shouldHideTooltipAt(mx, my) ? new ArrayList<>() : currenttip;
    }

    @Override
    public void guiTick(GuiContainer gui) {}

    @Override
    public void refresh(GuiContainer gui) {}

    @Override
    public void load(GuiContainer gui) {}

    @Override
    public ItemStack getStackUnderMouse(GuiContainer gui, int mousex, int mousey) {
        return null;
    }

    @Override
    public boolean objectUnderMouse(GuiContainer gui, int mousex, int mousey) {
        return shouldHideTooltipAt(mousex, mousey);
    }

    @Override
    public boolean shouldShowTooltip(GuiContainer gui) {
        Point mouse = GuiDraw.getMousePosition();
        return !shouldHideTooltipAt(mouse.x, mouse.y);
    }

    boolean shouldHideTooltipAt(int mousex, int mousey) {
        return isCurrentPanel(Minecraft.getMinecraft().currentScreen) && inside(mousex, mousey);
    }

    @Override
    public Map<String, String> handleHotkeys(GuiContainer gui, int mx, int my, Map<String, String> hotkeys) {
        return shouldHideTooltipAt(mx, my) ? new HashMap<>() : hotkeys;
    }

    @Override
    public boolean lastKeyTyped(GuiContainer gui, char keyChar, int keyID) {
        return false;
    }
}
