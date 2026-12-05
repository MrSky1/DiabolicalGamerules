package com.diabolical.defaultgamerules;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.PanoramaRenderer;
import com.diabolical.defaultgamerules.mixin.PanoramaRendererAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;

/** Centered editor with a continuously scrollable gamerule list and mod jump navigation. */
public final class GameruleEditorScreen extends Screen {
    private static final String CUSTOM_PANORAMA_PATH = "textures/gui/title/background/panorama/panorama";
    private final Screen parent;
    private static final long PANORAMA_INTRO_DURATION_NANOS = 1_200_000_000L;
    private static final float PANORAMA_INTRO_START_MULTIPLIER = 12.0F;
    private static boolean panoramaIntroPlayedThisSession;
    private long panoramaIntroStartNanos = -1L;
    private long lastPanoramaRenderNanos = -1L;
    private float panoramaSpinDegrees;
    private PanoramaRenderer customPanorama;
    private final boolean serverMode;
    private final Map<String, String> gamerules = new TreeMap<>(GameruleEditorScreen::compareRuleIds);
    private final Map<String, String> originalGamerules = new TreeMap<>(GameruleEditorScreen::compareRuleIds);
    private boolean originalSyncOldWorlds, originalRainbowOnHover, originalAnimatedText, originalAutoSave, originalAutoSyncChangedGamerules, originalButtonsVisible;
    private int originalAutoSaveInterval, originalHeadersColor, originalModHeadersColor;
    private final List<String> mods = new ArrayList<>();
    private boolean syncOldWorlds, rainbowOnHover, animatedText, autoSave, autoSyncChangedGamerules, buttonsVisible;
    private int autoSaveInterval;
    private int headersColor, modHeadersColor;
    private String status = "";
    private boolean dirty;
    private int autosaveTicks;
    private int activityStatusTicks;
    private int statusIdleTicks;
    private float bannerOpacity;
    private float versionLabelOpacity = 0.60F;
    private long lastVersionOpacityNanos;
    private Button addGameruleButton, saveButton, resetButton, doneButton;
    private int statusPriority;
    private boolean pendingAutosave;
    private static final int STATUS_PRIORITY_ACTIVITY = 1;
    private static final int STATUS_PRIORITY_UNSAVED = 2;
    private static final int STATUS_PRIORITY_AUTOSAVED = 3;
    private static final int STATUS_PRIORITY_SAVED = 4;
    private static final int ACTIVITY_STATUS_DURATION_TICKS = 48;
    private static final int STATUS_IDLE_TIMEOUT_TICKS = 180;
    private static final int STATUS_FADE_DURATION_TICKS = 20;
    private int scrollOffset;
    private int modScrollOffset;
    private int configScrollOffset;
    private float configScrollbarHover, listScrollbarHover;
    private boolean configScrollbarHovered, listScrollbarHovered;
    private int draggingScrollbar;
    private double scrollbarDragOffset;
    private static final int ROW_HEIGHT = 26;
    private static final int LIST_TOP = 296;
    private static final int ROWS_VISIBLE_MIN = 1;
    private static final int SIDEBAR_WIDTH = 112;

    public GameruleEditorScreen(Screen parent) { this(parent, null); }

    public GameruleEditorScreen(Screen parent, String serverSnapshot) {
        super(Component.literal("Diabolical Default Gamerules"));
        this.parent = parent;
        this.serverMode = serverSnapshot != null;
        gamerules.putAll(GameruleDefaults.getEditorGamerules());
        syncOldWorlds = GameruleDefaults.shouldPromptOldWorlds();
        rainbowOnHover = GameruleDefaults.rainbowOnHover();
        animatedText = GameruleDefaults.editorButtonTextAnimated();
        autoSave = GameruleDefaults.autoSaveEditorChanges();
        autoSyncChangedGamerules = GameruleDefaults.autoSyncChangedGamerules();
        autoSaveInterval = GameruleDefaults.autoSaveEditorInterval();
        buttonsVisible = GameruleDefaults.gameruleEditorButtonsVisible();
        headersColor = GameruleDefaults.editorHeadersColor() & 0xFFFFFF;
        modHeadersColor = GameruleDefaults.editorModHeadersColor() & 0xFFFFFF;
        if (serverSnapshot != null) loadSnapshot(serverSnapshot);
        originalGamerules.putAll(gamerules);
        originalSyncOldWorlds = syncOldWorlds;
        originalRainbowOnHover = rainbowOnHover;
        originalAnimatedText = animatedText;
        originalAutoSave = autoSave;
        originalAutoSyncChangedGamerules = autoSyncChangedGamerules;
        originalAutoSaveInterval = autoSaveInterval;
        originalButtonsVisible = buttonsVisible;
        originalHeadersColor = headersColor;
        originalModHeadersColor = modHeadersColor;
        rebuildMods();
    }

    private void loadSnapshot(String snapshot) {
        gamerules.clear();
        for (String line : snapshot.split("\n")) {
            int split = line.indexOf('=');
            if (split < 1) continue;
            String key = line.substring(0, split), value = line.substring(split + 1);
            switch (key) {
                case "syncDefaultsInOldWorld" -> syncOldWorlds = Boolean.parseBoolean(value);
                case "rainbowOnHover", "rainbowOutlineOnHover" -> rainbowOnHover = Boolean.parseBoolean(value);
                case "editorButtonTextAnimated", "editorButtonTextGrowsAndShrinks" -> animatedText = Boolean.parseBoolean(value);
                case "autoSaveEditorChanges" -> autoSave = Boolean.parseBoolean(value);
                case "autoSyncChangedGamerules" -> autoSyncChangedGamerules = Boolean.parseBoolean(value);
                case "gameruleEditorButtonsVisible" -> buttonsVisible = Boolean.parseBoolean(value);
                case "editorHeadersColor" -> {
                    try { headersColor = Math.max(0, Math.min(0xFFFFFF, Integer.parseInt(value.replace("#", ""), 16))); }
                    catch (NumberFormatException ignored) { headersColor = 0x6DD5BB; }
                }
                case "editorModHeadersColor" -> {
                    try { modHeadersColor = Math.max(0, Math.min(0xFFFFFF, Integer.parseInt(value.replace("#", ""), 16))); }
                    catch (NumberFormatException ignored) { modHeadersColor = 0xFFD700; }
                }
                case "autoSaveEditorInterval" -> {
                    try { autoSaveInterval = Math.max(1, Math.min(300, Integer.parseInt(value))); }
                    catch (NumberFormatException ignored) { autoSaveInterval = 30; }
                }
                default -> { if (key.startsWith("rule:")) gamerules.put(key.substring(5), value); }
            }
        }
        GameruleDefaults.updateRuntimeEditorButtonsVisible(buttonsVisible);
        GameruleDefaults.updateRuntimeEditorHeadersColor(headersColor);
        GameruleDefaults.updateRuntimeEditorModHeadersColor(modHeadersColor);
    }

    private String snapshot() {
        StringBuilder out = new StringBuilder();
        out.append("syncDefaultsInOldWorld=").append(syncOldWorlds).append("\n");
        out.append("rainbowOnHover=").append(rainbowOnHover).append("\n");
        out.append("editorButtonTextAnimated=").append(animatedText).append("\n");
        out.append("autoSaveEditorChanges=").append(autoSave).append("\n");
        out.append("autoSyncChangedGamerules=").append(autoSyncChangedGamerules).append("\n");
        out.append("autoSaveEditorInterval=").append(autoSaveInterval).append("\n");
        out.append("gameruleEditorButtonsVisible=").append(buttonsVisible).append("\n");
        out.append("editorHeadersColor=").append(String.format("%06X", headersColor)).append("\n");
        out.append("editorModHeadersColor=").append(String.format("%06X", modHeadersColor)).append("\n");
        gamerules.forEach((id, value) -> out.append("rule:").append(id).append("=").append(value).append("\n"));
        return out.toString();
    }

    private void rebuildMods() {
        mods.clear();
        java.util.TreeSet<String> uniqueMods = new java.util.TreeSet<>();
        for (String id : gamerules.keySet()) { String mod = namespace(id); if (!mod.equals(DiabolicalDefaultGamerules.MOD_ID)) uniqueMods.add(mod); }
        mods.addAll(uniqueMods);
        mods.sort((first, second) -> {
            if (first.equals("minecraft") != second.equals("minecraft")) return first.equals("minecraft") ? -1 : 1;
            return first.compareTo(second);
        });
    }

    private static String namespace(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    /** Visible list rows include one heading before each mod's gamerules. */
    private List<String> displayRows() {
        List<String> rows = new ArrayList<>();
        String previousMod = null;
        for (String id : gamerules.keySet()) {
            String mod = namespace(id);
            if (!mod.equals(previousMod)) {
                rows.add("#" + mod);
                previousMod = mod;
            }
            rows.add(id);
        }
        return rows;
    }

    private static int compareRuleIds(String first, String second) {
        String firstMod = namespace(first), secondMod = namespace(second);
        if (firstMod.equals("minecraft") != secondMod.equals("minecraft")) {
            return firstMod.equals("minecraft") ? -1 : 1;
        }
        int modOrder = firstMod.compareTo(secondMod);
        return modOrder != 0 ? modOrder : path(first).compareTo(path(second));
    }

    private static String path(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    private int configPanelWidth() { return Math.min(370, Math.max(220, width - 24)); }
    private int configLeft() { return (width - configPanelWidth()) / 2; }
    private int configControlX() { return configLeft() + configPanelWidth() - 80; }
    private int configLabelX() { return configLeft(); }

    private int sidebarX() { return 12; }
    private boolean showModSidebar() { return !gamerules.isEmpty() && mods.size() > 1; }
    private int sidebarWidth() { return showModSidebar() ? Math.min(SIDEBAR_WIDTH, Math.max(64, (width - 48) / 4)) : 0; }
    private int listLeft() { return showModSidebar() ? sidebarX() + sidebarWidth() + 12 : 12; }
    private int listRight() { return showModSidebar() ? width - listLeft() : width - 12; }
    private int listWidth() { return Math.max(80, listRight() - listLeft()); }
    private int controlWidth() { return Math.min(80, Math.max(52, listWidth() / 3)); }
    private int controlX() { return listRight() - 28 - controlWidth() - 8; }
    private int labelX() { return listLeft() + 8; }
    private int labelWidth() { return Math.max(24, controlX() - labelX() - 10); }
    // Keep controls at their normal readable size. When the window is short,
    // the Config panel becomes independently scrollable and gives the list more room.
    private int configViewportTop() { return 52; }
    private int configViewportBottom() { return Math.min(258, Math.max(110, height - 190)); }
    private int configScrollMax() { return Math.max(0, 274 - configViewportBottom()); }
    private int configWidgetY(int normalY) { return normalY - configScrollOffset; }
    private int configLabelY(int normalY) { return normalY - configScrollOffset; }
    private boolean configWidgetVisible(int normalY) {
        int y = configWidgetY(normalY);
        return y >= configViewportTop() && y + 20 <= configViewportBottom();
    }
    private int gamerulesHeaderY() { return configViewportBottom() + 10; }
    private int gamerulesDividerY() { return gamerulesHeaderY() + 12; }
    private int listTop() { return gamerulesDividerY() + 16; }
    private int listBottom() { return height - 60; }
    private int visibleRows() { return Math.max(ROWS_VISIBLE_MIN, (listBottom() - listTop()) / ROW_HEIGHT); }
    private int maxScroll() { return Math.max(0, displayRows().size() - visibleRows()); }
    private int visibleModRows() { return Math.max(1, (listBottom() - listTop()) / ROW_HEIGHT); }
    private int maxModScroll() { return Math.max(0, mods.size() - visibleModRows()); }
    private int modScrollbarThumbHeight() {
        int track = Math.max(1, listBottom() - listTop());
        return mods.size() <= visibleModRows() ? track
                : Math.max(14, Math.min(track, track * visibleModRows() / mods.size()));
    }
    private int modScrollbarThumbY() {
        int top = listTop(), track = Math.max(1, listBottom() - top), thumb = modScrollbarThumbHeight();
        return top + (maxModScroll() == 0 ? 0 : (track - thumb) * modScrollOffset / maxModScroll());
    }
    private void renderModScrollbar(GuiGraphics graphics) {
        if (maxModScroll() <= 0) return;
        int x = sidebarX() + sidebarWidth() - 3, top = listTop(), bottom = listBottom();
        int width = Math.round(4.0F + 3.0F * listScrollbarHover);
        int thumbY = modScrollbarThumbY(), thumbHeight = modScrollbarThumbHeight();
        graphics.fill(x - width / 2, top, x - width / 2 + width, bottom, 0x80000000);
        graphics.fill(x - width / 2, thumbY, x - width / 2 + width, thumbY + thumbHeight, 0xFFFFFFFF);
    }
    private boolean isModScrollbarHovered(double mouseX, double mouseY) {
        int x = sidebarX() + sidebarWidth() - 3;
        return showModSidebar() && maxModScroll() > 0 && mouseX >= x - 6 && mouseX <= x + 6
                && mouseY >= listTop() && mouseY <= listBottom();
    }

    private int scrollbarTrackTop(boolean config) { return config ? configViewportTop() : listTop(); }
    private int scrollbarTrackBottom(boolean config) { return config ? configViewportBottom() : listBottom(); }
    private int scrollbarMaxScroll(boolean config) { return config ? configScrollMax() : maxScroll(); }
    private int scrollbarContentSize(boolean config) {
        return config ? 274 - configViewportTop() : displayRows().size();
    }
    private int scrollbarVisibleSize(boolean config) {
        return config ? configViewportBottom() - configViewportTop() : visibleRows();
    }
    private int scrollbarX(boolean config) {
        // Keep the Config scrollbar outside the right edge of its controls.
        // The gamerule scrollbar sits just beyond the list viewport.
        return config ? configLeft() + configPanelWidth() + 6 : listRight() + 3;
    }
    private int scrollbarThumbHeight(boolean config) {
        int track = Math.max(1, scrollbarTrackBottom(config) - scrollbarTrackTop(config));
        int content = scrollbarContentSize(config);
        int visible = scrollbarVisibleSize(config);
        if (content <= visible) return track;
        int unit = config ? 1 : ROW_HEIGHT;
        return Math.max(14, Math.min(track, track * visible / Math.max(1, content)));
    }
    private int scrollbarThumbY(boolean config) {
        int top = scrollbarTrackTop(config);
        int track = Math.max(1, scrollbarTrackBottom(config) - top);
        int thumb = scrollbarThumbHeight(config);
        int max = scrollbarMaxScroll(config);
        int offset = config ? configScrollOffset : scrollOffset;
        return top + (max == 0 ? 0 : (track - thumb) * offset / max);
    }
    private void renderScrollbar(GuiGraphics graphics, boolean config) {
        int max = scrollbarMaxScroll(config);
        if (max <= 0) return;
        int top = scrollbarTrackTop(config), bottom = scrollbarTrackBottom(config);
        int x = scrollbarX(config), thumbY = scrollbarThumbY(config), thumbHeight = scrollbarThumbHeight(config);
        float hover = config ? configScrollbarHover : listScrollbarHover;
        int trackWidth = Math.round(4.0F + 3.0F * hover);
        int thumbWidth = Math.round(4.0F + 3.0F * hover);
        int centerX = x + 1;
        // Expand the semi-transparent track and solid white thumb together on hover.
        graphics.fill(centerX - trackWidth / 2, top, centerX - trackWidth / 2 + trackWidth, bottom, 0x80000000);
        graphics.fill(centerX - thumbWidth / 2, thumbY, centerX - thumbWidth / 2 + thumbWidth, thumbY + thumbHeight, 0xFFFFFFFF);
    }
    private boolean isScrollbarHovered(double mouseX, double mouseY, boolean config) {
        return scrollbarMaxScroll(config) > 0 && mouseX >= scrollbarX(config) - 5
                && mouseX <= scrollbarX(config) + 5
                && mouseY >= scrollbarTrackTop(config) && mouseY <= scrollbarTrackBottom(config);
    }
    private void setModScrollbarFromMouse(double mouseY) {
        int top = listTop(), track = Math.max(1, listBottom() - top);
        int thumb = modScrollbarThumbHeight(), travel = Math.max(1, track - thumb);
        int desiredTop = (int)Math.round(mouseY - scrollbarDragOffset);
        modScrollOffset = Math.round((float)clamp(desiredTop - top, 0, travel) / travel * maxModScroll());
        rebuildWidgets();
    }
    private void setScrollbarFromMouse(boolean config, double mouseY) {
        int top = scrollbarTrackTop(config), track = Math.max(1, scrollbarTrackBottom(config) - top);
        int thumb = scrollbarThumbHeight(config), travel = Math.max(1, track - thumb);
        int desiredTop = (int)Math.round(mouseY - scrollbarDragOffset);
        int position = clamp(desiredTop - top, 0, travel);
        int value = Math.round((float)position / travel * scrollbarMaxScroll(config));
        if (config) configScrollOffset = value; else scrollOffset = value;
        rebuildWidgets();
    }

    private String fitText(String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String ellipsis = "...";
        int end = value.length();
        while (end > 0 && font.width(value.substring(0, end) + ellipsis) > maxWidth) end--;
        return end == 0 ? "" : value.substring(0, end) + ellipsis;
    }

    @Override protected void init() {
        // Play the opening pan only once per game session, on the main editor screen.
        if (!panoramaIntroPlayedThisSession) {
            panoramaIntroPlayedThisSession = true;
            panoramaIntroStartNanos = System.nanoTime();
        }

        // Keep the renderer instance across widget rebuilds so scrolling and resizing
        // never reset the panorama's current rotation.
        if (customPanorama == null) {
            customPanorama = hasCompleteCustomPanorama()
                    ? new PanoramaRenderer(new CubeMap(ResourceLocation.fromNamespaceAndPath(
                            DiabolicalDefaultGamerules.MOD_ID, CUSTOM_PANORAMA_PATH)))
                    : null;
        }

        // Keep offsets inside the current scrollable ranges before creating widgets.
        scrollOffset = clamp(scrollOffset, 0, maxScroll());
        modScrollOffset = clamp(modScrollOffset, 0, maxModScroll());
        configScrollOffset = clamp(configScrollOffset, 0, configScrollMax());
        int center = width / 2;
        int configControlX = configControlX();
        if (configWidgetVisible(58)) addRenderableWidget(new EditorToggleButton(configControlX, configWidgetY(58), 75, 20,
                b -> { syncOldWorlds = !syncOldWorlds; changed(); }, () -> syncOldWorlds,
                "If enabled, a prompt will appear when you join an old world, asking if you want to apply default gamerules to it."));
        if (configWidgetVisible(82)) addRenderableWidget(new EditorToggleButton(configControlX, configWidgetY(82), 75, 20,
                b -> { rainbowOnHover = !rainbowOnHover; changed(); }, () -> rainbowOnHover,
                "If enabled, the editor button outline and text scroll through colors of the rainbow while being hovered."));
        if (configWidgetVisible(106)) addRenderableWidget(new EditorToggleButton(configControlX, configWidgetY(106), 75, 20,
                b -> { animatedText = !animatedText; changed(); }, () -> animatedText,
                "If enabled, the editor button text will be animated while being hovered."));
        if (configWidgetVisible(130)) addRenderableWidget(new EditorToggleButton(configControlX, configWidgetY(130), 75, 20,
                b -> { autoSave = !autoSave; changed(); }, () -> autoSave,
                "If enabled, the editor will autosave your changes at every interval."));
        if (configWidgetVisible(178)) addRenderableWidget(new EditorToggleButton(configControlX, configWidgetY(178), 75, 20,
                b -> { autoSyncChangedGamerules = !autoSyncChangedGamerules; changed(); }, () -> autoSyncChangedGamerules,
                "If enabled, the mod will automatically sync default gamerule changes saved in the editor."));
        if (configWidgetVisible(154)) addRenderableWidget(new EditorToggleButton(configControlX, configWidgetY(154), 75, 20,
                b -> { buttonsVisible = !buttonsVisible; GameruleDefaults.updateRuntimeEditorButtonsVisible(buttonsVisible); changed(); }, () -> buttonsVisible,
                "If enabled, a button to bring up the Config / Gamerules editor will appear on the main and pause menu."));
        EditBox intervalInput = new EditBox(font, configControlX - 10, configWidgetY(204), 85, 20, Component.literal("Autosave interval"));
        intervalInput.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.literal("Interval between autosaves, in seconds. Default is 30 seconds.")));
        intervalInput.setValue(Integer.toString(autoSaveInterval));
        intervalInput.setFilter(v -> v.isEmpty() || v.matches("\\d{1,3}"));
        intervalInput.setResponder(v -> {
            try {
                int parsed = Integer.parseInt(v), clamped = Math.max(1, Math.min(300, parsed));
                if (parsed != clamped) intervalInput.setValue(Integer.toString(clamped));
                if (clamped != autoSaveInterval) { autoSaveInterval = clamped; changed(); }
            } catch (NumberFormatException ignored) { }
        });
        if (configWidgetVisible(204)) addRenderableWidget(intervalInput);

        EditBox headersColorInput = new EditBox(font, configControlX - 10, configWidgetY(228), 85, 20, Component.literal("Interface header color"));
        headersColorInput.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.literal("The hexidecimal color of the various headers in the editor interface.")));
        headersColorInput.setMaxLength(6);
        headersColorInput.setFilter(v -> v.matches("[0-9a-fA-F]{0,6}"));
        headersColorInput.setValue(String.format("%06X", headersColor));
        headersColorInput.setResponder(v -> {
            // Clearing the field is a temporary editing state. Restore the
            // default interface-header color instead of retaining a stale value.
            int parsed = v.isEmpty() ? 0x6DD5BB
                    : Math.max(0, Math.min(0xFFFFFF, Integer.parseInt(v, 16)));
            if (parsed != headersColor) {
                headersColor = parsed;
                GameruleDefaults.updateRuntimeEditorHeadersColor(headersColor);
                changed();
            }
        });
        if (configWidgetVisible(228)) addRenderableWidget(headersColorInput);

        EditBox modHeadersColorInput = new EditBox(font, configControlX - 10, configWidgetY(252), 85, 20, Component.literal("Mod header color"));
        modHeadersColorInput.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.literal("The hexidecimal color of the mod headers found in the gamerule lists.")));
        modHeadersColorInput.setMaxLength(6);
        modHeadersColorInput.setFilter(v -> v.matches("[0-9a-fA-F]{0,6}"));
        modHeadersColorInput.setValue(String.format("%06X", modHeadersColor));
        modHeadersColorInput.setResponder(v -> {
            // Clearing the field is a temporary editing state. Treat it as the
            // default gold value so rebuilding the screen or saving cannot
            // preserve a stale partial value.
            int parsed = v.isEmpty() ? 0xFFD700
                    : Math.max(0, Math.min(0xFFFFFF, Integer.parseInt(v, 16)));
            if (parsed != modHeadersColor) {
                modHeadersColor = parsed;
                GameruleDefaults.updateRuntimeEditorModHeadersColor(modHeadersColor);
                changed();
            }
        });
        if (configWidgetVisible(252)) addRenderableWidget(modHeadersColorInput);

        List<String> rows = displayRows();
        int rowStart = Math.min(scrollOffset, maxScroll());
        int count = Math.min(visibleRows(), rows.size() - rowStart);
        int rowControlX = controlX();
        int rowControlWidth = controlWidth();
        for (int i = 0; i < count; i++) {
            String row = rows.get(rowStart + i);
            if (row.startsWith("#")) continue;
            String id = row, value = gamerules.get(id);
            int y = listTop() + i * ROW_HEIGHT + 3;
            if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                addRenderableWidget(new EditorToggleButton(rowControlX, y, Math.min(68, rowControlWidth), 20,
                        b -> { gamerules.put(id, Boolean.toString(!Boolean.parseBoolean(gamerules.get(id)))); changed(); rebuildWidgets(); },
                        () -> Boolean.parseBoolean(gamerules.get(id))));
            } else {
                EditBox input = new EditBox(font, rowControlX, y, rowControlWidth, 20, Component.literal(id));
                input.setValue(value);
                input.setFilter(v -> v.isEmpty() || v.matches("-?\\d{0,10}"));
                input.setResponder(v -> { if (v.matches("-?\\d+")) { gamerules.put(id, v); changed(); } });
                addRenderableWidget(input);
            }
            addRenderableWidget(new GameruleRemoveButton(listRight() - 24, y, 20, 20, b -> {
                gamerules.remove(id);
                rebuildMods();
                scrollOffset = clamp(scrollOffset, 0, maxScroll());
                modScrollOffset = clamp(modScrollOffset, 0, maxModScroll());
                showActivityStatus("Gamerule removed");
                rebuildWidgets();
            }));
        }

        int modCount = showModSidebar() ? Math.min(visibleModRows(), mods.size() - Math.min(modScrollOffset, maxModScroll())) : 0;
        for (int i = 0; i < modCount; i++) {
            String mod = mods.get(modScrollOffset + i);
            int y = listTop() + i * ROW_HEIGHT + 3;
            int buttonWidth = Math.max(40, sidebarWidth() - 16);
            addRenderableWidget(new ModJumpButton(sidebarX() + (sidebarWidth() - buttonWidth) / 2, y,
                    buttonWidth, 18, Component.literal(fitText(mod, buttonWidth - 12)), b -> jumpToMod(mod)));
        }

        int bottom = actionButtonY();
        addGameruleButton = addRenderableWidget(Button.builder(Component.literal("Add Gamerule"),
                b -> minecraft.setScreen(new GameruleSelectionScreen(this, gamerules)))
                .bounds(center - 186, bottom, 90, 20).build());
        saveButton = addRenderableWidget(Button.builder(Component.literal("Save").withStyle(ChatFormatting.GREEN), b -> save())
                .bounds(center - 92, bottom, 90, 20).build());
        resetButton = addRenderableWidget(Button.builder(Component.literal("Reset").withStyle(ChatFormatting.RED),
                b -> resetGamerules()).bounds(center + 2, bottom, 90, 20).build());
        doneButton = addRenderableWidget(Button.builder(Component.literal("Done"), b -> doneAndSave())
                .bounds(center + 96, bottom, 90, 20).build());
    }

    private void jumpToMod(String mod) {
        List<String> rows = displayRows();
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).equals("#" + mod)) { scrollOffset = index; break; }
        }
        rebuildWidgets();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isScrollbarHovered(mouseX, mouseY, true)) {
            draggingScrollbar = 1;
            configScrollbarHover = 1.0F;
            configScrollbarHovered = true;
            scrollbarDragOffset = mouseY - scrollbarThumbY(true);
            if (mouseY < scrollbarThumbY(true) || mouseY > scrollbarThumbY(true) + scrollbarThumbHeight(true)) {
                scrollbarDragOffset = scrollbarThumbHeight(true) / 2.0;
                setScrollbarFromMouse(true, mouseY);
            }
            return true;
        }
        if (button == 0 && isModScrollbarHovered(mouseX, mouseY)) {
            draggingScrollbar = 3;
            listScrollbarHover = 1.0F;
            listScrollbarHovered = true;
            scrollbarDragOffset = mouseY - modScrollbarThumbY();
            if (mouseY < modScrollbarThumbY() || mouseY > modScrollbarThumbY() + modScrollbarThumbHeight()) {
                scrollbarDragOffset = modScrollbarThumbHeight() / 2.0;
                setModScrollbarFromMouse(mouseY);
            }
            return true;
        }
        if (button == 0 && isScrollbarHovered(mouseX, mouseY, false)) {
            draggingScrollbar = 2;
            listScrollbarHover = 1.0F;
            listScrollbarHovered = true;
            scrollbarDragOffset = mouseY - scrollbarThumbY(false);
            if (mouseY < scrollbarThumbY(false) || mouseY > scrollbarThumbY(false) + scrollbarThumbHeight(false)) {
                scrollbarDragOffset = scrollbarThumbHeight(false) / 2.0;
                setScrollbarFromMouse(false, mouseY);
            }
            return true;
        }
        if (button == 0 && isTitleHovered(mouseX, mouseY)) {
            Util.getPlatform().openFile(GameruleDefaults.getConfigPath().toFile());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isTitleHovered(double mouseX, double mouseY) {
        int titleWidth = font.width(title);
        int titleLeft = (width - titleWidth) / 2;
        return mouseX >= titleLeft && mouseX <= titleLeft + titleWidth
                && mouseY >= 16 && mouseY <= 29;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar == 1) { setScrollbarFromMouse(true, mouseY); return true; }
        if (draggingScrollbar == 2) { setScrollbarFromMouse(false, mouseY); return true; }
        if (draggingScrollbar == 3) { setModScrollbarFromMouse(mouseY); return true; }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingScrollbar != 0) {
            draggingScrollbar = 0;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= configViewportTop() && mouseY < configViewportBottom()
                && configScrollMax() > 0) {
            configScrollOffset = clamp(configScrollOffset - (int)Math.signum(scrollY) * 18, 0, configScrollMax());
            rebuildWidgets();
            return true;
        }
        if (mouseY >= listTop() && mouseY < listBottom()) {
            if (mouseX >= sidebarX() && mouseX < listLeft()) modScrollOffset = clamp(modScrollOffset - (int)Math.signum(scrollY) * 3, 0, maxModScroll());
            else if (mouseX >= listLeft() && mouseX < listRight()) scrollOffset = clamp(scrollOffset - (int)Math.signum(scrollY) * 3, 0, maxScroll());
            else return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private int actionButtonY() {
        return height - 37 - (bannerOpacity > 0.0F ? 20 : 0);
    }

    private void setStatus(String message) {
        status = message;
        statusIdleTicks = 0;
        bannerOpacity = message.isEmpty() ? 0.0F : 1.0F;
    }

    private void changed() {
        dirty = true;
        // A new edit invalidates the previous save confirmation.
        setStatus("Unsaved changes");
        statusPriority = STATUS_PRIORITY_UNSAVED;
        activityStatusTicks = 0;
        autosaveTicks = 0;
    }

    private void showActivityStatus(String message) {
        dirty = true;
        // This is a new edit, so any previous save confirmation is no longer
        // current. Show the activity notice, then return to the unsaved state.
        setStatus(message);
        statusPriority = STATUS_PRIORITY_ACTIVITY;
        activityStatusTicks = ACTIVITY_STATUS_DURATION_TICKS;
        autosaveTicks = 0;
    }

    private void drawConfigOption(GuiGraphics graphics, int mouseX, int mouseY,
                                  String label, String configKey, boolean modified, int y) {
        String displayedText = isConfigLabelHovered(mouseX, mouseY, label, y) ? configKey : label;
        graphics.drawString(font, configLabel(displayedText, modified), configLabelX(), y, 0xFFFFFF);
    }

    private boolean isConfigLabelHovered(double mouseX, double mouseY, String label, int y) {
        int labelWidth = font.width(label);
        return mouseX >= configLabelX() && mouseX <= configLabelX() + labelWidth
                && mouseY >= y - 2 && mouseY <= y + font.lineHeight;
    }

    private Component configLabel(String label, boolean modified) {
        return Component.literal(label).withStyle(style -> style.withItalic(modified));
    }

    private void markSavedBaseline() {
        originalGamerules.clear();
        originalGamerules.putAll(gamerules);
        originalSyncOldWorlds = syncOldWorlds;
        originalRainbowOnHover = rainbowOnHover;
        originalAnimatedText = animatedText;
        originalAutoSave = autoSave;
        originalAutoSyncChangedGamerules = autoSyncChangedGamerules;
        originalAutoSaveInterval = autoSaveInterval;
        originalButtonsVisible = buttonsVisible;
        originalHeadersColor = headersColor;
        originalModHeadersColor = modHeadersColor;
    }

    private void resetGamerules() {
        gamerules.clear();
        rebuildMods();
        scrollOffset = 0;
        modScrollOffset = 0;
        changed();
        setStatus("Config reset");
        statusPriority = STATUS_PRIORITY_ACTIVITY;
        rebuildWidgets();
    }

    private void doneAndSave() {
        save();
        minecraft.setScreen(parent);
    }

    private void save() {
        save(false);
    }

    private void save(boolean autosave) {
        pendingAutosave = autosave;
        try {
            if (serverMode) {
                NetworkHandler.saveEditor(snapshot());
                setStatus("Saving changes...");
                statusPriority = autosave ? STATUS_PRIORITY_AUTOSAVED : STATUS_PRIORITY_SAVED;
            } else {
                GameruleDefaults.saveEditorConfig(gamerules, syncOldWorlds, rainbowOnHover, animatedText, autoSave, autoSyncChangedGamerules, autoSaveInterval, buttonsVisible, headersColor, modHeadersColor);
                markSavedBaseline();
                setStatus(autosave ? "Changes autosaved" : "Changes saved successfully");
                statusPriority = autosave ? STATUS_PRIORITY_AUTOSAVED : STATUS_PRIORITY_SAVED;
            }
            dirty = false; autosaveTicks = 0;
        } catch (IOException exception) {
            setStatus("Save failed - check the log");
            statusPriority = STATUS_PRIORITY_SAVED;
            pendingAutosave = false;
        }
    }

    @Override public void tick() {
        if (activityStatusTicks > 0 && --activityStatusTicks == 0
                && statusPriority == STATUS_PRIORITY_ACTIVITY) {
            setStatus("Unsaved changes");
            statusPriority = STATUS_PRIORITY_UNSAVED;
        }
        if (!status.isEmpty()) {
            statusIdleTicks++;
            if (statusIdleTicks > STATUS_IDLE_TIMEOUT_TICKS) {
                bannerOpacity = Math.max(0.0F, bannerOpacity - 1.0F / STATUS_FADE_DURATION_TICKS);
                if (bannerOpacity <= 0.0F) setStatus("");
            }
        }
        // Drag ID 1 is the Config scrollbar; drag ID 2 is the Gamerules scrollbar.
        boolean configHeld = draggingScrollbar == 1;
        boolean listHeld = draggingScrollbar == 2 || draggingScrollbar == 3;
        configScrollbarHover += (((configScrollbarHovered || configHeld) ? 1.0F : 0.0F) - configScrollbarHover) * 0.35F;
        listScrollbarHover += (((listScrollbarHovered || listHeld) ? 1.0F : 0.0F) - listScrollbarHover) * 0.35F;
        // The status banner temporarily lifts the action row; keep this in sync with rendering.
        int buttonY = actionButtonY();
        if (addGameruleButton != null) addGameruleButton.setY(buttonY);
        if (saveButton != null) saveButton.setY(buttonY);
        if (resetButton != null) resetButton.setY(buttonY);
        if (doneButton != null) doneButton.setY(buttonY);
        if (autoSave && dirty && ++autosaveTicks >= autoSaveInterval * 20) save(true);
    }

    private boolean hasCompleteCustomPanorama() {
        for (int face = 0; face < 6; face++) {
            ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(
                    DiabolicalDefaultGamerules.MOD_ID, CUSTOM_PANORAMA_PATH + "_" + face + ".png");
            if (minecraft.getResourceManager().getResource(texture).isEmpty()) return false;
        }
        return true;
    }

    private double panoramaScrollSpeed() {
        if (minecraft == null || minecraft.options == null) return 1.0D;
        try {
            return minecraft.options.panoramaSpeed().get();
        } catch (RuntimeException ignored) {
            return 1.0D;
        }
    }

    private float panoramaIntroSpeedMultiplier(long now) {
        if (panoramaIntroStartNanos < 0L) return 1.0F;

        double progress = (double) (now - panoramaIntroStartNanos) / PANORAMA_INTRO_DURATION_NANOS;
        if (progress >= 1.0D) {
            panoramaIntroStartNanos = -1L;
            return 1.0F;
        }

        // Ease the speed from 12x down to the user's selected normal speed.
        double remaining = 1.0D - Math.max(0.0D, progress);
        return (float) (1.0D + (PANORAMA_INTRO_START_MULTIPLIER - 1.0D) * remaining * remaining);
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (customPanorama != null) {
            long now = System.nanoTime();
            if (lastPanoramaRenderNanos < 0L) lastPanoramaRenderNanos = now;
            double elapsedSeconds = (now - lastPanoramaRenderNanos) / 1_000_000_000.0;
            lastPanoramaRenderNanos = now;

            // PanoramaRenderer advances its private spin internally; tickDelta is
            // interpolation, not a speed control. Set the actual angle ourselves.
            float introMultiplier = panoramaIntroSpeedMultiplier(now);
            panoramaSpinDegrees = (panoramaSpinDegrees
                    + (float) (elapsedSeconds * 2.0 * panoramaScrollSpeed() * introMultiplier)) % 360.0F;
            ((PanoramaRendererAccessor) customPanorama).diabolicalGamerules$setSpin(panoramaSpinDegrees);
            customPanorama.render(graphics, width, height, 1.0F, partialTick);
        } else {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        configScrollbarHovered = isScrollbarHovered(mouseX, mouseY, true) || draggingScrollbar == 1;
        listScrollbarHovered = isScrollbarHovered(mouseX, mouseY, false) || isModScrollbarHovered(mouseX, mouseY) || draggingScrollbar == 2;
        renderBackground(graphics, mouseX, mouseY, partialTick);
        if (showModSidebar()) graphics.fill(sidebarX(), listTop() - 2, sidebarX() + sidebarWidth(), listBottom(), 0x80000000);
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        boolean titleHovered = isTitleHovered(mouseX, mouseY);
        Component titleText = titleHovered
                ? title.copy().withStyle(ChatFormatting.AQUA, ChatFormatting.UNDERLINE,
                        ChatFormatting.ITALIC)
                : title;
        graphics.drawCenteredString(font, titleText, center, 18, 0xFFFFFF);
        graphics.drawCenteredString(font, "Config", center, 38, GameruleDefaults.editorHeadersColor());
        graphics.fill(configLeft(), 50, configLeft() + configPanelWidth(), 51, 0xFFFFFFFF);
        graphics.enableScissor(configLeft(), configViewportTop(), configLeft() + configPanelWidth(), configViewportBottom());
        drawConfigOption(graphics, mouseX, mouseY, "Sync default gamerules in old worlds", "syncDefaultsInOldWorld", syncOldWorlds != originalSyncOldWorlds, configLabelY(64));
        drawConfigOption(graphics, mouseX, mouseY, "Rainbow animation while hovering", "rainbowOnHover", rainbowOnHover != originalRainbowOnHover, configLabelY(88));
        drawConfigOption(graphics, mouseX, mouseY, "Editor button text animated while hovering", "editorButtonTextAnimated", animatedText != originalAnimatedText, configLabelY(112));
        drawConfigOption(graphics, mouseX, mouseY, "Editor will autosave changes", "autoSaveEditorChanges", autoSave != originalAutoSave, configLabelY(136));
        drawConfigOption(graphics, mouseX, mouseY, "Autosync saved gamerule changes", "autoSyncChangedGamerules", autoSyncChangedGamerules != originalAutoSyncChangedGamerules, configLabelY(184));
        drawConfigOption(graphics, mouseX, mouseY, "Autosave interval (seconds)", "autoSaveEditorInterval", autoSaveInterval != originalAutoSaveInterval, configLabelY(209));
        drawConfigOption(graphics, mouseX, mouseY, "Editor buttons visible", "gameruleEditorButtonsVisible", buttonsVisible != originalButtonsVisible, configLabelY(160));
        drawConfigOption(graphics, mouseX, mouseY, "Interface header color", "editorHeadersColor", headersColor != originalHeadersColor, configLabelY(233));
        drawConfigOption(graphics, mouseX, mouseY, "Mod header color", "editorModHeadersColor", modHeadersColor != originalModHeadersColor, configLabelY(257));
        graphics.disableScissor();
        renderScrollbar(graphics, true);
        graphics.drawCenteredString(font, "Gamerules", center, gamerulesHeaderY(), GameruleDefaults.editorHeadersColor());
        graphics.fill(listLeft(), gamerulesDividerY(), listRight(), gamerulesDividerY() + 1, 0xFFFFFFFF);
        if (showModSidebar()) graphics.drawString(font, "Scroll to Mod", sidebarX(), listTop() - 15, GameruleDefaults.editorHeadersColor());

        List<String> rows = displayRows();
        graphics.enableScissor(listLeft(), listTop() - 2, listRight(), listBottom());
        int rowStart = Math.min(scrollOffset, maxScroll());
        int renderCount = Math.min(visibleRows(), rows.size() - rowStart);
        for (int i = 0; i < renderCount; i++) {
            String row = rows.get(rowStart + i);
            int y = listTop() + i * ROW_HEIGHT;
            if (row.startsWith("#")) {
                graphics.fill(listLeft(), y + 1, listRight(), y + ROW_HEIGHT - 2, 0x88000000);
                String heading = fitText(row.substring(1), listWidth() - 16);
                int headingX = listLeft() + (listWidth() - font.width(heading)) / 2;
                graphics.drawString(font, heading, headingX, y + 8, GameruleDefaults.editorModHeadersColor(), true);
            } else {
                String path = row.substring(row.indexOf(':') + 1);
                Component label = Component.literal(path).withStyle(style -> style.withItalic(!java.util.Objects.equals(gamerules.get(row), originalGamerules.get(row))));
                MarqueeText.draw(graphics, font, label, labelX(), y + 8, labelWidth(), 0xFFDDDDDD, false);
            }
        }
        graphics.disableScissor();
        renderScrollbar(graphics, false);
        if (showModSidebar()) renderModScrollbar(graphics);

        if (!status.isEmpty() && bannerOpacity > 0.0F) {
            int alpha = Math.round(255.0F * bannerOpacity);
            graphics.fill(center - 160, height - 25, center + 160, height - 5, (alpha * 200 / 255 << 24) | 0x00202020);
            graphics.renderOutline(center - 160, height - 25, 320, 20, (alpha << 24) | 0x00777777);
            int baseColor = status.equals("Gamerule removed") || status.equals("Config reset") || status.startsWith("Save failed")
                    ? 0xFFFF5555
                    : status.equals("Gamerule added") ? 0xFF55FF55
                    : status.startsWith("Unsaved") ? 0xFFFFFF55
                    : status.startsWith("Saving") ? 0xFF55FFFF : 0xFF55FF55;
            graphics.drawCenteredString(font, status, center, height - 19, (alpha << 24) | (baseColor & 0x00FFFFFF));
        }
        if (titleHovered) {
            graphics.renderTooltip(font, Component.literal("Click to open the config file."), mouseX, mouseY);
        }
        String version = net.neoforged.fml.ModList.get().getModContainerById(DiabolicalDefaultGamerules.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString()).orElse("unknown");
        String versionLabel = "Diabolical Default Gamerules | v" + version;
        // Keep the gamerule viewport unchanged. Use the gap above the buttons
        // only when it can contain the full label height; otherwise place the
        // label at the bottom-right and narrow its horizontal viewport to the
        // area beside the centered status banner.
        int versionY = height - font.lineHeight - 5;
        int versionMaxWidth = Math.max(40, width - 10);
        if (bannerOpacity > 0.0F) {
            int bannerTop = height - 25;
            int buttonBottom = actionButtonY() + 20;
            int gapTop = buttonBottom + 4;
            int gapBottom = bannerTop - 4;
            if (gapBottom - gapTop >= font.lineHeight) {
                versionY = gapBottom - font.lineHeight;
            } else {
                int bannerRight = width / 2 + 165;
                versionMaxWidth = Math.max(40, width - bannerRight - 5);
            }
        }
        int versionX = width - 5 - versionMaxWidth;
        boolean versionHovered = mouseX >= versionX && mouseX <= width - 5
                && mouseY >= versionY - 2 && mouseY <= versionY + font.lineHeight + 1;
        long opacityNow = System.nanoTime();
        if (lastVersionOpacityNanos == 0L) lastVersionOpacityNanos = opacityNow;
        float opacityStep = Math.min(1.0F, (opacityNow - lastVersionOpacityNanos) / 370_000_000.0F);
        float targetOpacity = versionHovered ? 1.0F : 0.60F;
        versionLabelOpacity += (targetOpacity - versionLabelOpacity) * opacityStep;
        lastVersionOpacityNanos = opacityNow;
        int versionAlpha = Math.round(255.0F * versionLabelOpacity);
        int versionColor = (versionAlpha << 24) | 0x00C0C0C0;
        if (font.width(versionLabel) <= versionMaxWidth) {
            graphics.drawString(font, versionLabel, width - 5 - font.width(versionLabel), versionY, versionColor, false);
        } else {
            MarqueeText.draw(graphics, font, Component.literal(versionLabel), versionX, versionY,
                    versionMaxWidth, versionColor, false);
        }
    }

    public void setSaveResult(boolean success) {
        if (success) markSavedBaseline();
        setStatus(success ? (dirty ? "Unsaved changes" : "Changes saved successfully") : "Save failed - check the server log");
        statusPriority = success && dirty ? STATUS_PRIORITY_UNSAVED
                : success && pendingAutosave ? STATUS_PRIORITY_AUTOSAVED : STATUS_PRIORITY_SAVED;
        if (success && !dirty && pendingAutosave) setStatus("Changes autosaved");
        pendingAutosave = false;
        activityStatusTicks = 0;
    }
    void addGamerule(String id, String value) {
        if (gamerules.putIfAbsent(id, value) == null) {
            rebuildMods();
            showActivityStatus("Gamerule added");
        }
    }
    @Override public boolean isPauseScreen() { return minecraft.hasSingleplayerServer(); }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
