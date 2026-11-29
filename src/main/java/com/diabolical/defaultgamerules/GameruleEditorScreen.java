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
import net.minecraft.network.chat.Component;

/** Centered editor with a continuously scrollable gamerule list and mod jump navigation. */
public final class GameruleEditorScreen extends Screen {
    private final Screen parent;
    private final boolean serverMode;
    private final Map<String, String> gamerules = new TreeMap<>();
    private final List<String> mods = new ArrayList<>();
    private boolean syncOldWorlds, rainbowOutline, animatedText, autoSave;
    private int autoSaveInterval;
    private String status = "All changes saved";
    private boolean dirty;
    private int autosaveTicks;
    private int scrollOffset;
    private int modScrollOffset;
    private EditBox intervalInput;
    private static final int ROW_HEIGHT = 24;
    private static final int LIST_TOP = 226;
    private static final int ROWS_VISIBLE_MIN = 1;
    private static final int SIDEBAR_WIDTH = 112;

    public GameruleEditorScreen(Screen parent) { this(parent, null); }

    public GameruleEditorScreen(Screen parent, String serverSnapshot) {
        super(Component.literal("Diabolical Default Gamerules"));
        this.parent = parent;
        this.serverMode = serverSnapshot != null;
        gamerules.putAll(GameruleDefaults.getEditorGamerules());
        syncOldWorlds = GameruleDefaults.shouldPromptOldWorlds();
        rainbowOutline = GameruleDefaults.rainbowOutlineOnHover();
        animatedText = GameruleDefaults.editorButtonTextGrowsAndShrinks();
        autoSave = GameruleDefaults.autoSaveEditorChanges();
        autoSaveInterval = GameruleDefaults.autoSaveEditorInterval();
        if (serverSnapshot != null) loadSnapshot(serverSnapshot);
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
                case "rainbowOutlineOnHover" -> rainbowOutline = Boolean.parseBoolean(value);
                case "editorButtonTextGrowsAndShrinks" -> animatedText = Boolean.parseBoolean(value);
                case "autoSaveEditorChanges" -> autoSave = Boolean.parseBoolean(value);
                case "autoSaveEditorInterval" -> {
                    try { autoSaveInterval = Math.max(1, Math.min(300, Integer.parseInt(value))); }
                    catch (NumberFormatException ignored) { autoSaveInterval = 30; }
                }
                default -> { if (key.startsWith("rule:")) gamerules.put(key.substring(5), value); }
            }
        }
    }

    private String snapshot() {
        StringBuilder out = new StringBuilder();
        out.append("syncDefaultsInOldWorld=").append(syncOldWorlds).append("\n");
        out.append("rainbowOutlineOnHover=").append(rainbowOutline).append("\n");
        out.append("editorButtonTextGrowsAndShrinks=").append(animatedText).append("\n");
        out.append("autoSaveEditorChanges=").append(autoSave).append("\n");
        out.append("autoSaveEditorInterval=").append(autoSaveInterval).append("\n");
        gamerules.forEach((id, value) -> out.append("rule:").append(id).append("=").append(value).append("\n"));
        return out.toString();
    }

    private void rebuildMods() {
        mods.clear();
        java.util.TreeSet<String> uniqueMods = new java.util.TreeSet<>();
        for (String id : gamerules.keySet()) uniqueMods.add(namespace(id));
        mods.addAll(uniqueMods);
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

    private int visibleRows() { return Math.max(ROWS_VISIBLE_MIN, (height - LIST_TOP - 58) / ROW_HEIGHT); }
    private int maxScroll() { return Math.max(0, displayRows().size() - visibleRows()); }
    private int maxModScroll() { return Math.max(0, mods.size() - visibleRows()); }

    @Override protected void init() {
        // Keep offsets inside the current scrollable ranges before creating widgets.
        scrollOffset = clamp(scrollOffset, 0, maxScroll());
        modScrollOffset = clamp(modScrollOffset, 0, maxModScroll());
        int center = width / 2;
        addRenderableWidget(new EditorToggleButton(center + 105, 52, 75, 20, syncOldWorlds,
                b -> { syncOldWorlds = !syncOldWorlds; changed(); }, () -> syncOldWorlds));
        addRenderableWidget(new EditorToggleButton(center + 105, 76, 75, 20, rainbowOutline,
                b -> { rainbowOutline = !rainbowOutline; changed(); }, () -> rainbowOutline,
                "If enabled, the Editor button outline scrolls through colors of the rainbow while being hovered on."));
        addRenderableWidget(new EditorToggleButton(center + 105, 100, 75, 20, animatedText,
                b -> { animatedText = !animatedText; changed(); }, () -> animatedText,
                "If enabled, the Editor button text will shrink and grow in a sine wave while being hovered on."));
        addRenderableWidget(new EditorToggleButton(center + 105, 124, 75, 20, autoSave,
                b -> { autoSave = !autoSave; changed(); }, () -> autoSave));
        intervalInput = new EditBox(font, center + 85, 150, 95, 20, Component.literal("Autosave interval"));
        intervalInput.setValue(Integer.toString(autoSaveInterval));
        intervalInput.setFilter(v -> v.isEmpty() || v.matches("\\d{1,3}"));
        intervalInput.setResponder(v -> {
            try {
                int parsed = Integer.parseInt(v), clamped = Math.max(1, Math.min(300, parsed));
                if (parsed != clamped) intervalInput.setValue(Integer.toString(clamped));
                if (clamped != autoSaveInterval) { autoSaveInterval = clamped; changed(); }
            } catch (NumberFormatException ignored) { }
        });
        addRenderableWidget(intervalInput);

        List<String> rows = displayRows();
        int rowStart = Math.min(scrollOffset, maxScroll());
        int count = Math.min(visibleRows(), rows.size() - rowStart);
        int listX = center - 170;
        for (int i = 0; i < count; i++) {
            String row = rows.get(rowStart + i);
            if (row.startsWith("#")) continue;
            String id = row, value = gamerules.get(id);
            int y = LIST_TOP + i * ROW_HEIGHT;
            if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                addRenderableWidget(new EditorToggleButton(listX + 210, y, 68, 20, Boolean.parseBoolean(value),
                        b -> { gamerules.put(id, Boolean.toString(!Boolean.parseBoolean(gamerules.get(id)))); changed(); rebuildWidgets(); },
                        () -> Boolean.parseBoolean(gamerules.get(id))));
            } else {
                EditBox input = new EditBox(font, listX + 198, y, 80, 20, Component.literal(id));
                input.setValue(value);
                input.setFilter(v -> v.isEmpty() || v.matches("-?\\d{0,10}"));
                input.setResponder(v -> { if (v.matches("-?\\d+")) { gamerules.put(id, v); changed(); } });
                addRenderableWidget(input);
            }
        }

        int modCount = Math.min(visibleRows(), mods.size() - Math.min(modScrollOffset, maxModScroll()));
        for (int i = 0; i < modCount; i++) {
            String mod = mods.get(modScrollOffset + i);
            int y = LIST_TOP + i * ROW_HEIGHT;
            addRenderableWidget(Button.builder(Component.literal(mod), b -> jumpToMod(mod))
                    .bounds(center - 300, y, SIDEBAR_WIDTH, 20).build());
        }

        int bottom = height - 52;
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save()).bounds(center - 123, bottom, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Add Gamerule"),
                b -> minecraft.setScreen(new GameruleSelectionScreen(this, gamerules)))
                .bounds(center - 45, bottom, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> minecraft.setScreen(parent)).bounds(center + 53, bottom, 70, 20).build());
    }

    private void jumpToMod(String mod) {
        List<String> rows = displayRows();
        for (int index = 0; index < rows.size(); index++) {
            if (rows.get(index).equals("#" + mod)) { scrollOffset = index; break; }
        }
        rebuildWidgets();
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int center = width / 2;
        if (mouseY >= LIST_TOP && mouseY < height - 48) {
            if (mouseX >= center - 310 && mouseX < center - 180) modScrollOffset = clamp(modScrollOffset - (int)Math.signum(scrollY) * 3, 0, maxModScroll());
            else if (mouseX >= center - 180 && mouseX < center + 130) scrollOffset = clamp(scrollOffset - (int)Math.signum(scrollY) * 3, 0, maxScroll());
            else return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private void changed() { dirty = true; status = "Unsaved changes"; autosaveTicks = 0; }

    private void save() {
        try {
            if (serverMode) {
                NetworkHandler.saveEditor(snapshot());
                status = "Saving changes...";
            } else {
                GameruleDefaults.saveEditorConfig(gamerules, syncOldWorlds, rainbowOutline, animatedText, autoSave, autoSaveInterval);
                status = "All changes saved successfully";
            }
            dirty = false; autosaveTicks = 0;
        } catch (IOException exception) { status = "Save failed - check the log"; }
    }

    @Override public void tick() {
        if (autoSave && dirty && ++autosaveTicks >= autoSaveInterval * 20) save();
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        graphics.drawCenteredString(font, title, center, 18, 0xFFFFFF);
        graphics.drawCenteredString(font, "Config", center, 38, 0xFFFF55);
        graphics.drawString(font, "Sync defaults in old worlds", center - 185, 58, 0xFFFFFF);
        graphics.drawString(font, "Rainbow outline on hover", center - 185, 82, 0xFFFFFF);
        graphics.drawString(font, "Editor text grows and shrinks", center - 185, 106, 0xFFFFFF);
        graphics.drawString(font, "Automatically save editor changes", center - 185, 130, 0xFFFFFF);
        graphics.drawString(font, "Autosave interval (seconds)", center - 185, 155, 0xFFFFFF);
        graphics.drawCenteredString(font, "Gamerules", center, 174, 0xFFFF55);
        graphics.drawString(font, "Mods", center - 300, LIST_TOP - 15, 0xFFFF55);
        graphics.drawString(font, "Saved overrides: " + gamerules.size(), center - 170, LIST_TOP - 15, 0xFFFFFF);

        List<String> rows = displayRows();
        graphics.enableScissor(center - 180, LIST_TOP - 2, center + 120, height - 42);
        int rowStart = Math.min(scrollOffset, maxScroll());
        int renderCount = Math.min(visibleRows(), rows.size() - rowStart);
        for (int i = 0; i < renderCount; i++) {
            String row = rows.get(rowStart + i);
            int y = LIST_TOP + i * ROW_HEIGHT;
            if (row.startsWith("#")) {
                graphics.fill(center - 180, y, center + 120, y + 20, 0x884A4A4A);
                graphics.drawString(font, row.substring(1), center - 174, y + 6, 0xFFFFFF55);
            } else {
                String path = row.substring(row.indexOf(':') + 1);
                graphics.drawString(font, path, center - 164, y + 6, 0xFFDDDDDD);
            }
        }
        graphics.disableScissor();

        graphics.fill(center - 160, height - 25, center + 160, height - 5, 0xCC202020);
        graphics.renderOutline(center - 160, height - 25, 320, 20, 0xFF777777);
        int color = status.startsWith("Save failed") ? 0xFFFF5555 : status.startsWith("Unsaved") ? 0xFFFFFF55 : status.startsWith("Saving") ? 0xFF55FFFF : 0xFF55FF55;
        graphics.drawCenteredString(font, status, center, height - 19, color);
    }

    public void setSaveResult(boolean success) {
        status = success ? (dirty ? "Unsaved changes" : "All changes saved successfully") : "Save failed - check the server log";
    }
    void addGamerule(String id, String value) { gamerules.putIfAbsent(id, value); rebuildMods(); changed(); }
    Map<String, String> gamerules() { return gamerules; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
