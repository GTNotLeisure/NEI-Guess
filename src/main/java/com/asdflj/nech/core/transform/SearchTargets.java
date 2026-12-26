package com.asdflj.nech.core.transform;

import java.util.List;

public class SearchTargets {

    private static final String ITEM_NAMES = "codechicken.nei.ItemList$PatternItemFilter";

    private static final List<String> REGEX = List.of(
        ITEM_NAMES + ":matches",
        "net.p455w0rd.wirelesscraftingterminal.client.me.ItemRepo:updateView",
        "com.glodblock.github.client.me.FluidRepo:updateView",
        "com.glodblock.github.client.me.EssentiaRepo:updateView",
        "com.glodblock.github.client.me.FluidRepo:addEntriesToView",
        "com.sinthoras.visualprospecting.integration.model.layers.UndergroundFluidLayerManager:computeSearch",
        "com.sinthoras.visualprospecting.database.veintypes.VeinType:matchesPattern",
        "com.sinthoras.visualprospecting.database.veintypes.VeinTypeCaching:lambda$recalculateSearch$0",
        "stevesaddons.interfaces.GuiLabeler:getSearchedStrings",
        "stevesaddons.asm.StevesHooks:containerAdvancedSearch",
        "appeng.integration.modules.NEIHelpers.NEICellSearchFilter$Filter:matches",
        "com.glodblock.github.nei.NEISearchFilter$Filter:matches",
        "mcp.mobius.waila.handlers.nei.ModNameFilter$Filter:matches",
        "mcp.mobius.waila.handlers.nei.OreDictFilter$Filter:matches",
        "net.noiraude.gtnhcredits.repository.CreditsController:getRegexFilteredNames",
        "stevesaddons.threading.SearchItems$SearchEntry:search");

    private static final List<String> STRINGS = List.of(
        "extracells.gui.GuiFluidTerminal:updateFluids",
        "extracells.gui.GuiFluidStorage:updateFluids",
        "witchinggadgets.client.ThaumonomiconIndexSearcher:buildEntryList",
        "net.glease.tc4tweak.modules.researchBrowser.ThaumonomiconIndexSearcher:buildEntryList",
        "com.emil.tcautoresearchgtnh.client.GuiAspectWeights:updateFilter()V",
        "com.emil.tcautoresearchgtnh.client.GuiResearchQueue:applyFilter()V",
        "appeng.client.gui.implementations.GuiInterfaceTerminal:refreshList",
        "appeng.client.gui.implementations.GuiInterfaceTerminal:itemStackMatchesSearchTerm",
        "appeng.client.gui.implementations.GuiInterfaceTerminal:interfaceSectionMatchesSearchTerm",
        "appeng.client.gui.implementations.GuiInterfaceTerminal$InterfaceTerminalList:update",
        "appeng.client.gui.implementations.GuiCraftConfirm:updateSearchGoToList",
        "appeng.client.gui.implementations.GuiCraftConfirm:updateFilteredList",
        "appeng.client.gui.implementations.GuiCraftingCPU:updateSearchGoToList",
        "appeng.container.implementations.CraftingCpuEntry:matchesSearch",
        "appeng.client.gui.widgets.GuiCraftingTree:updateSearchGoToList",
        "com.glodblock.github.client.gui.GuiInterfaceTerminalWireless:refreshList",
        "com.glodblock.github.client.gui.GuiInterfaceTerminalWireless:itemStackMatchesSearchTerm",
        "com.glodblock.github.client.gui.GuiInterfaceWireless$InterfaceWirelessList:updateList",
        "com.glodblock.github.client.gui.GuiInterfaceWireless:itemStackMatchesSearchTerm",
        "com.glodblock.github.client.gui.GuiInterfaceWireless$InterfaceWirelessList:update",
        "com.glodblock.github.client.gui.GuiLevelTerminal$LevelTerminalList:update",
        "com.glodblock.github.client.gui.GuiLevelTerminal:itemStackMatchesSearchTerm",
        "com.glodblock.github.client.gui.GuiLevelTerminal:stackMatchesSearchTerm",
        "vswe.stevesfactory.components.ComponentMenuLiquid:updateSearch",
        "vswe.stevesfactory.components.ComponentMenuItem:updateSearch",
        "vswe.stevesfactory.components.ComponentMenuContainer$2:updateSearch",
        "betterquesting.api2.client.gui.panels.lists.CanvasQuestSearch:queryMatches",
        "betterquesting.api2.client.gui.panels.lists.CanvasQuestDatabase:queryMatches",
        "betterquesting.api2.client.gui.panels.lists.CanvasItemDatabase:queryMatches",
        "betterquesting.api2.client.gui.panels.lists.CanvasFluidDatabase:queryMatches",
        "betterquesting.api2.client.gui.panels.lists.CanvasEntityDatabase:queryMatches",
        "betterquesting.api2.client.gui.panels.lists.CanvasFileDirectory:queryMatches",
        "betterquesting.client.gui2.editors.GuiTaskEditor$1:queryMatches",
        "betterquesting.client.gui2.editors.GuiRewardEditor$1:queryMatches",
        "me.towdium.jecalculation.utils.Utilities$I18n:contains",
        "logisticspipes.gui.orderer.GuiOrderer:isSearched",
        "logisticspipes.gui.orderer.GuiRequestTable:isSearched",
        "logisticspipes.gui.popup.GuiAddMacro:isSearched",
        "logisticspipes.gui.popup.GuiAddTracking:isSearched",
        "crazypants.enderio.machine.invpanel.client.ItemFilter$ModFilter:matches",
        "crazypants.enderio.machine.invpanel.client.ItemFilter$NameFilter:matches",
        "journeymap.client.ui.waypoint.WaypointManager:updateItems",
        "WayFarMap.client.gui.GuiItemPicker:applyFilter",
        "WayFarMap.client.gui.GuiWaypointList:matches",
        "dev.rndmorris.salisarcana.lib.ResearchHelper:matchesTerm",
        "net.noiraude.gtnhcredits.repository.CreditsController:getRegexFilteredNames",
        "mrtjp.projectred.transportation.GuiRequester$$anonfun$stringMatch$1$1:apply",
        "mrtjp.projectred.transportation.GuiRequester$$anonfun$fallbackStringMatch$1$1:apply",
        "mrtjp.core.gui.NodeItemList$$anonfun$stringMatch$1$1:apply",
        "gregtech.crossmod.navigator.PowerfailLayerManager:matchesSearch",
        "gregtech.crossmod.navigator.PowerfailLayerManager:onSearch",
        "gregtech.common.gui.modularui.multiblock.MTEVoidMinerBaseGui:matchesSearch",
        "gregtech.common.gui.modularui.multiblock.dronecentre.DroneCentreGuiUtil:matchesSearchFilter",
        "gregtech.common.gui.modularui.multiblock.dronecentre.panel.ProductionPanel:clientMatchesSearchFilter",
        "gregtech.common.gui.modularui.multiblock.dronecentre.widget.CameraViewportWidget:matchesAndMore",
        "gregtech.common.gui.modularui.item.RedstoneSnifferGui:processAdvancedFrequencies",
        "gregtech.common.gui.modularui.multiblock.TileEntityModuleMinerGui:asteroidContainsOre",
        "detrav.gui.OresList:setFilter",
        "binnie.core.machines.storage.WindowCompartment$9:updateSearch",
        "binnie.core.craftgui.database.WindowAbstractDatabase$2$1:isValid",
        "binnie.extratrees.craftgui.ControlTileSelect:refresh",
        "binnie.genetics.craftgui.ControlGeneScroll:refresh",
        "binnie.genetics.gui.AnalystPageDatabase$1:onTextEdit",
        "vazkii.botania.client.gui.lexicon.GuiLexiconIndex:matchesSearch",
        "vazkii.botania.client.gui.lexicon.GuiLexiconHistory:buildEntries",
        "tuhljin.automagy.gui.GUIScribe:updateStacksDisplay",
        "tuhljin.automagy.gui.GUIScribe:updateRequestedStacksDisplay",
        "blockrenderer6343.integration.nei.GuiMultiblockHandler:matchesSearch",
        "com.creativemd.creativecore.common.gui.controls.GuiItemStackSelector:shouldShowItem",
        "com.creativemd.littletiles.common.gui.BlockDisplayWidget$DropDownWrapper:updateFilter",
        "com.chaosthedude.naturescompass.gui.GuiNaturesCompass:findMatchedBiomes",
        "com.brandon3055.draconicevolution.client.gui.componentguis.GUIManual:isValidPage",
        "serverutils.lib.gui.misc.GuiSelectItemStack$ItemStackButton:shouldAdd",
        "serverutils.lib.gui.misc.GuiButtonListBase$2:add",
        "serverutils.lib.gui.CheckBoxList:getActiveEntries",
        "me.eigenraven.personalspace.gui.WBlockDropdown:updateFilteredEntries",
        "com.github.lunatrius.ingameinfo.client.gui.GuiTagList:filter",
        "com.eldrinn.tasknh.gui.widget.TaskListWidget:matchesQuery",
        "com.gtnewhorizons.angelica.client.gui.FontConfigScreen:filterFonts",
        "com.gtnewhorizons.angelica.client.gui.DynamicLightsEntityFilter:containsAllTerms",
        "net.coderbot.iris.shaderpack.option.menu.ShaderSearchEngine:computeMatchTier",
        "me.flashyreese.mods.reeses_sodium_options.util.StringUtils:fuzzySearch",
        "com.leobeliik.extremesoundmuffler.gui.MainScreen:updateText",
        "com.gitlab.cdagaming.craftpresence.utils.gui.impl.DynamicSelectorGui:getFilteredList",
        "com.gitlab.cdagaming.unilib.utils.gui.impl.SelectorGui:getFilteredList",
        "com.hfstudio.guidenh.bridge.preview.FluidPreviewService:search",
        "com.hfstudio.guidenh.guide.internal.editor.reference.GuideEditorReferenceCatalog:search",
        "com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialSearchSupport:filterFlatEntries",
        "com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialSearchSupport:filterGroupedEntries",
        "com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialPageResolver:matchesSourceTranslationQuery",
        "com.hfstudio.guidenh.guide.mediawiki.MediaWikiSpecialPageResolver:matchesPageTranslationSelector",
        "com.hfstudio.guidenh.guide.internal.syntax.values.NameSnapshot:match",
        "com.hfstudio.guidenh.integration.betterquesting.BetterQuestingBindingProvider:search",
        "com.hfstudio.guidenh.integration.thaumcraft.ThaumcraftBindingProvider:search",
        "com.hfstudio.guidenh.client.capture.ui.CaptureBatchPanel:filtered",
        "com.hfstudio.guidenh.client.capture.ui.CaptureSettingsPanel:filter");

    private SearchTargets() {}

    public static boolean usesItemAliases(String owner) {
        return ITEM_NAMES.equals(owner.replace('/', '.'));
    }

    public static String[] regexMethods() {
        return REGEX.toArray(new String[0]);
    }

    public static String[] stringMethods() {
        return STRINGS.toArray(new String[0]);
    }
}
