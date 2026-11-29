package com.diabolical.defaultgamerules;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameRules;

/** Client-side editor for the local gamerule defaults file. */
public final class GameruleEditorScreen extends Screen {
    private final Screen parent;\n    private final boolean serverMode;
    private final Map<String, String> gamerules = new TreeMap<>();
    private boolean syncOldWorlds, rainbowOutline, animatedText, autoSave;
    private int autoSaveInterval;
    private String status = "All changes saved";
    private int scroll;\n    private int page;
    private EditBox intervalInput;

    public GameruleEditorScreen(Screen parent) {
        super(Component.literal("Diabolical Default Gamerules"));
        this.parent = parent;
        gamerules.putAll(GameruleDefaults.getEditorGamerules());
        syncOldWorlds = GameruleDefaults.shouldPromptOldWorlds();
        rainbowOutline = GameruleDefaults.rainbowOutlineOnHover();
        animatedText = GameruleDefaults.editorButtonTextGrowsAndShrinks();
        autoSave = GameruleDefaults.autoSaveEditorChanges();
        autoSaveInterval = GameruleDefaults.autoSaveEditorInterval();
    }

    @Override protected void init() {
        int center = width / 2;
        int bottom = height - 34;
        addRenderableWidget(new EditorToggleButton(center + 75, 48, 75, 20, syncOldWorlds, b -> changed(), () -> syncOldWorlds));
        addRenderableWidget(Button.builder(Component.literal("Sync defaults in old worlds"), b -> {}).bounds(center - 150, 48, 215, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Rainbow outline on hover"), b -> {}).bounds(center - 150, 72, 215, 20).build());
        addRenderableWidget(new EditorToggleButton(center + 75, 72, 75, 20, rainbowOutline, b -> { rainbowOutline = !rainbowOutline; changed(); }, () -> rainbowOutline));
        addRenderableWidget(Button.builder(Component.literal("Editor text grows and shrinks"), b -> {}).bounds(center - 150, 96, 215, 20).build());
        addRenderableWidget(new EditorToggleButton(center + 75, 96, 75, 20, animatedText, b -> { animatedText = !animatedText; changed(); }, () -> animatedText));
        addRenderableWidget(Button.builder(Component.literal("Automatically save editor changes"), b -> {}).bounds(center - 150, 120, 215, 20).build());
        addRenderableWidget(new EditorToggleButton(center + 75, 120, 75, 20, autoSave, b -> { autoSave = !autoSave; changed(); }, () -> autoSave));

        intervalInput = new EditBox(font, center - 40, 146, 80, 20, Component.literal("Autosave interval"));
        intervalInput.setValue(Integer.toString(autoSaveInterval));
        intervalInput.setFilter(v -> v.isEmpty() || v.matches("\\d{1,3}"));
        intervalInput.setResponder(v -> { try { autoSaveInterval = Math.max(1, Math.min(300, Integer.parseInt(v))); changed(); } catch (NumberFormatException ignored) {} });
        addRenderableWidget(intervalInput);

        addRenderableWidget(Button.builder(Component.literal("Add"), b -> minecraft.setScreen(new GameruleSelectionScreen(this, gamerules))).bounds(center - 150, 174, 75, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> { page = Math.max(0, page - 1); rebuildWidgets(); }).bounds(center - 70, 174, 75, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> { if ((page + 1) * 8 < gamerules.size()) page++; rebuildWidgets(); }).bounds(center + 10, 174, 75, 20).build());

        int rowY = 222;
        int rowCount = 0;
        for (var entry : gamerules.entrySet()) {
            if (rowCount >= 8) break;
            String id = entry.getKey();
            String value = entry.getValue();
            int y = rowY + rowCount * 24;
            addRenderableWidget(Button.builder(Component.literal(id), b -> {}).bounds(12, y, 190, 20).build());
            if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                addRenderableWidget(new EditorToggleButton(center + 35, y, 75, 20, Boolean.parseBoolean(value), b -> {
                    gamerules.put(id, Boolean.toString(!Boolean.parseBoolean(gamerules.get(id))));
                    changed();
                }, () -> Boolean.parseBoolean(gamerules.get(id))));
            } else {
                EditBox valueInput = new EditBox(font, center + 15, y, 100, 20, Component.literal(id));
                valueInput.setValue(value);
                valueInput.setFilter(v -> v.isEmpty() || v.matches("-?\\\\d{0,10}"));
                valueInput.setResponder(v -> { if (v.matches("-?\\\\d+")) { gamerules.put(id, v); changed(); } });
                addRenderableWidget(valueInput);
            }
            rowCount++;
        }
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save()).bounds(center + 5, bottom, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> minecraft.setScreen(parent)).bounds(center + 80, bottom, 70, 20).build());
    }

    private void changed() {
        status = "Unsaved changes";
    }

    private void save() {
        try {
            GameruleDefaults.saveEditorConfig(gamerules, syncOldWorlds, rainbowOutline, animatedText, autoSave, autoSaveInterval);
            status = "All changes saved successfully";
        } catch (IOException exception) {
            status = "Save failed - check the log";
        }
    }

    @Override public void tick() {
        if (intervalInput != null) intervalInput.tick();
        if (autoSave && "Unsaved changes".equals(status)) {
            // A one-second UI tick counter is used below to avoid saving on every frame.
            if (++autosaveTicks >= autoSaveInterval * 20) { autosaveTicks = 0; save(); }
        } else autosaveTicks = 0;
    }
    private int autosaveTicks;

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        graphics.drawString(font, "Config", 12, 50, 0xFFFF55);
        graphics.drawString(font, "Gamerules", 12, 202, 0xFFFF55);
        graphics.drawString(font, "Saved gamerule overrides: " + gamerules.size(), 12, 220, 0xFFFFFF);
        int y = 242;
        int shown = 0;
        for (var entry : gamerules.entrySet()) {
            if (shown++ >= 5) break;
            graphics.drawString(font, entry.getKey() + " = " + entry.getValue(), 20, y, 0xDDDDDD);
            y += 13;
        }
        graphics.fill(width / 2 - 160, height - 54, width / 2 + 160, height - 34, 0xCC202020);
        graphics.renderOutline(width / 2 - 160, height - 54, 320, 20, 0xFF777777);
        graphics.drawCenteredString(font, status, width / 2, height - 48, status.startsWith("Save failed") ? 0xFFFF5555 : status.startsWith("Unsaved") ? 0xFFFFFF55 : status.startsWith("Saving") ? 0xFF55FFFF : 0xFF55FF55);
    }

    void addGamerule(String id, String value) {
        gamerules.putIfAbsent(id, value);
        changed();
    }
    Map<String, String> gamerules() { return gamerules; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
