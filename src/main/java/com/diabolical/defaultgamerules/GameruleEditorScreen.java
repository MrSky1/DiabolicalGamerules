package com.diabolical.defaultgamerules;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shared editor UI. Local menu sessions save locally; command sessions save on the server. */
public final class GameruleEditorScreen extends Screen {
    private final Screen parent;
    private final boolean serverMode;
    private final Map<String, String> gamerules = new TreeMap<>();
    private boolean syncOldWorlds;
    private boolean rainbowOutline;
    private boolean animatedText;
    private boolean autoSave;
    private int autoSaveInterval;
    private String status = "All changes saved";
    private boolean dirty;
    private int autosaveTicks;
    private int page;
    private EditBox intervalInput;

    public GameruleEditorScreen(Screen parent) {
        this(parent, null);
    }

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
    }

    private void loadSnapshot(String snapshot) {
        gamerules.clear();
        for (String line : snapshot.split("\n")) {
            int split = line.indexOf('=');
            if (split < 1) continue;
            String key = line.substring(0, split);
            String value = line.substring(split + 1);
            switch (key) {
                case "syncDefaultsInOldWorld" -> syncOldWorlds = Boolean.parseBoolean(value);
                case "rainbowOutlineOnHover" -> rainbowOutline = Boolean.parseBoolean(value);
                case "editorButtonTextGrowsAndShrinks" -> animatedText = Boolean.parseBoolean(value);
                case "autoSaveEditorChanges" -> autoSave = Boolean.parseBoolean(value);
                case "autoSaveEditorInterval" -> {
                    try { autoSaveInterval = Math.max(1, Math.min(300, Integer.parseInt(value))); }
                    catch (NumberFormatException ignored) { autoSaveInterval = 30; }
                }
                default -> {
                    if (key.startsWith("rule:")) gamerules.put(key.substring(5), value);
                }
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

    @Override
    protected void init() {
        int center = width / 2;
        int bottom = height - 58;

        addRenderableWidget(new EditorToggleButton(center + 75, 48, 75, 20, syncOldWorlds,
                b -> { syncOldWorlds = !syncOldWorlds; changed(); }, () -> syncOldWorlds));
        addRenderableWidget(new EditorToggleButton(center + 75, 72, 75, 20, rainbowOutline,
                b -> { rainbowOutline = !rainbowOutline; changed(); }, () -> rainbowOutline,
                "If enabled, the Editor button outline scrolls through colors of the rainbow while being hovered on."));
        addRenderableWidget(new EditorToggleButton(center + 75, 96, 75, 20, animatedText,
                b -> { animatedText = !animatedText; changed(); }, () -> animatedText,
                "If enabled, the Editor button text will shrink and grow in a sine wave while being hovered on."));
        addRenderableWidget(new EditorToggleButton(center + 75, 120, 75, 20, autoSave,
                b -> { autoSave = !autoSave; changed(); }, () -> autoSave));

        intervalInput = new EditBox(font, center + 55, 146, 95, 20, Component.literal("Autosave interval"));
        intervalInput.setValue(Integer.toString(autoSaveInterval));
        intervalInput.setFilter(v -> v.isEmpty() || v.matches("\\d{1,3}"));
        intervalInput.setResponder(v -> {
            try {
                int parsed = Integer.parseInt(v);
                int clamped = Math.max(1, Math.min(300, parsed));
                if (parsed != clamped) intervalInput.setValue(Integer.toString(clamped));
                if (clamped != autoSaveInterval) { autoSaveInterval = clamped; changed(); }
            } catch (NumberFormatException ignored) {}
        });
        addRenderableWidget(intervalInput);

        addRenderableWidget(Button.builder(Component.literal("Add"), b -> minecraft.setScreen(new GameruleSelectionScreen(this, gamerules))).bounds(center - 150, 174, 75, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> { page = Math.max(0, page - 1); rebuildWidgets(); }).bounds(center - 70, 174, 75, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> { if ((page + 1) * 8 < gamerules.size()) page++; rebuildWidgets(); }).bounds(center + 10, 174, 75, 20).build());

        int rowY = 222;
        int rowCount = 0;
        int skipped = 0;
        for (var entry : gamerules.entrySet()) {
            if (skipped++ < page * 8) continue;
            if (rowCount >= 8) break;
            String id = entry.getKey();
            String value = entry.getValue();
            int y = rowY + rowCount * 24;
            if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")) {
                addRenderableWidget(new EditorToggleButton(center + 35, y, 75, 20, Boolean.parseBoolean(value),
                        b -> { gamerules.put(id, Boolean.toString(!Boolean.parseBoolean(gamerules.get(id)))); changed(); },
                        () -> Boolean.parseBoolean(gamerules.get(id))));
            } else {
                EditBox valueInput = new EditBox(font, center + 15, y, 100, 20, Component.literal(id));
                valueInput.setValue(value);
                valueInput.setFilter(v -> v.isEmpty() || v.matches("-?\\d{0,10}"));
                valueInput.setResponder(v -> {
                    if (v.matches("-?\\d+")) { gamerules.put(id, v); changed(); }
                });
                addRenderableWidget(valueInput);
            }
            rowCount++;
        }

        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save()).bounds(center + 5, bottom, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> minecraft.setScreen(parent)).bounds(center + 80, bottom, 70, 20).build());
    }

    private void changed() {
        dirty = true;
        status = "Unsaved changes";
        autosaveTicks = 0;
    }

    private void save() {
        try {
            if (serverMode) {
                NetworkHandler.saveEditor(snapshot());
                status = "Saving changes...";
            } else {
                GameruleDefaults.saveEditorConfig(gamerules, syncOldWorlds, rainbowOutline, animatedText, autoSave, autoSaveInterval);
                status = "All changes saved successfully";
            }
            dirty = false;
            autosaveTicks = 0;
        } catch (IOException exception) {
            status = "Save failed - check the log";
        }
    }

    @Override
    public void tick() {
        if (intervalInput != null) intervalInput.tick();
        if (autoSave && dirty) {
            if (++autosaveTicks >= autoSaveInterval * 20) save();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        graphics.drawString(font, "Config", 12, 50, 0xFFFF55);
        graphics.drawString(font, "Sync defaults in old worlds", width / 2 - 150, 54, 0xFFFFFF);
        graphics.drawString(font, "Rainbow outline on hover", width / 2 - 150, 78, 0xFFFFFF);
        graphics.drawString(font, "Editor text grows and shrinks", width / 2 - 150, 102, 0xFFFFFF);
        graphics.drawString(font, "Automatically save editor changes", width / 2 - 150, 126, 0xFFFFFF);
        graphics.drawString(font, "Autosave interval (seconds)", width / 2 - 150, 152, 0xFFFFFF);
        graphics.drawString(font, "Gamerules", 12, 202, 0xFFFF55);
        graphics.drawString(font, "Saved gamerule overrides: " + gamerules.size() + " | Page " + (page + 1), 12, 212, 0xFFFFFF);
        int rowY = 228;
        int row = 0;
        int skipped = 0;
        String previousMod = "";
        for (var entry : gamerules.entrySet()) {
            if (skipped++ < page * 8) continue;
            if (row >= 8) break;
            String id = entry.getKey();
            int separator = id.indexOf(':');
            String modId = separator >= 0 ? id.substring(0, separator) : "minecraft";
            String ruleName = separator >= 0 ? id.substring(separator + 1) : id;
            String label = modId.equals(previousMod) ? "  " + ruleName : modId + " / " + ruleName;
            graphics.drawString(font, label, 18, rowY + row * 24 + 6, 0xDDDDDD);
            previousMod = modId;
            row++;
        }
        graphics.fill(width / 2 - 160, height - 26, width / 2 + 160, height - 6, 0xCC202020);
        graphics.renderOutline(width / 2 - 160, height - 26, 320, 20, 0xFF777777);
        int statusColor = status.startsWith("Save failed") ? 0xFFFF5555
                : status.startsWith("Unsaved") ? 0xFFFFFF55
                : status.startsWith("Saving") ? 0xFF55FFFF : 0xFF55FF55;
        graphics.drawCenteredString(font, status, width / 2, height - 20, statusColor);
    }

    public void setSaveResult(boolean success) {
        status = success ? (dirty ? "Unsaved changes" : "All changes saved successfully") : "Save failed - check the server log";
    }

    void addGamerule(String id, String value) {
        gamerules.putIfAbsent(id, value);
        changed();
    }

    Map<String, String> gamerules() { return gamerules; }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
