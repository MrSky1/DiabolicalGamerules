package com.diabolical.defaultgamerules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameRules;

/** Scrollable registered-gamerule picker with owning-mod jump navigation. */
public final class GameruleSelectionScreen extends Screen {
    private final GameruleEditorScreen parent;
    private final Map<String, String> existing;
    private final List<String> available = new ArrayList<>();
    private final List<String> mods = new ArrayList<>();
    private int scrollOffset, modScrollOffset;
    private static final int TOP = 62, ROW = 24;

    public GameruleSelectionScreen(GameruleEditorScreen parent, Map<String, String> existing) {
        super(Component.literal("Add Gamerule"));
        this.parent = parent;
        this.existing = existing;
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                add(key.getId(), new GameRules().getRule(key).serialize());
            }
            @Override public void visitInteger(GameRules.Key<GameRules.IntegerValue> key, GameRules.Type<GameRules.IntegerValue> type) {
                add(key.getId(), new GameRules().getRule(key).serialize());
            }
            private void add(String name, String value) {
                String id = GameruleDefaults.editorRuleId(name);
                if (!existing.containsKey(id)) available.add(id + "=" + value);
            }
        });
        available.sort(Comparator.comparing((String v) -> namespace(v)).thenComparing(GameruleSelectionScreen::path));
        TreeSet<String> groups = new TreeSet<>();
        for (String item : available) groups.add(namespace(item));
        mods.addAll(groups);
    }

    private static String namespace(String item) {
        String id = item.substring(0, item.indexOf('='));
        return id.substring(0, id.indexOf(':'));
    }
    private static String path(String item) {
        String id = item.substring(0, item.indexOf('='));
        return id.substring(id.indexOf(':') + 1);
    }
    private int visibleRows() { return Math.max(1, (height - TOP - 48) / ROW); }
    private int maxScroll() { return Math.max(0, available.size() - visibleRows()); }
    private int maxModScroll() { return Math.max(0, mods.size() - visibleRows()); }

    @Override protected void init() {
        int center = width / 2;
        int count = Math.min(visibleRows(), available.size() - Math.min(scrollOffset, maxScroll()));
        for (int i = 0; i < count; i++) {
            String item = available.get(scrollOffset + i);
            String id = item.substring(0, item.indexOf('='));
            addRenderableWidget(Button.builder(Component.literal(id), b -> {
                parent.addGamerule(id, item.substring(item.indexOf('=') + 1));
                minecraft.setScreen(parent);
            }).bounds(center - 170, TOP + i * ROW, 300, 20).build());
        }
        int sideCount = Math.min(visibleRows(), mods.size() - Math.min(modScrollOffset, maxModScroll()));
        for (int i = 0; i < sideCount; i++) {
            String mod = mods.get(modScrollOffset + i);
            addRenderableWidget(Button.builder(Component.literal(mod), b -> jumpToMod(mod))
                    .bounds(center - 300, TOP + i * ROW, 112, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.setScreen(parent))
                .bounds(center - 45, height - 30, 90, 20).build());
    }

    private void jumpToMod(String mod) {
        for (int i = 0; i < available.size(); i++) {
            if (namespace(available.get(i)).equals(mod)) { scrollOffset = i; break; }
        }
        rebuildWidgets();
    }
    private static int clamp(int v, int max) { return Math.max(0, Math.min(max, v)); }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int center = width / 2;
        if (mouseY >= TOP && mouseY < height - 36) {
            if (mouseX >= center - 310 && mouseX < center - 180) modScrollOffset = clamp(modScrollOffset - (int)Math.signum(scrollY) * 3, maxModScroll());
            else if (mouseX >= center - 180 && mouseX < center + 140) scrollOffset = clamp(scrollOffset - (int)Math.signum(scrollY) * 3, maxScroll());
            else return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        graphics.drawCenteredString(font, title, center, 20, 0xFFFFFF);
        graphics.drawCenteredString(font, "Select a gamerule to add", center, 38, 0xAAAAAA);
        graphics.drawString(font, "Mods", center - 300, TOP - 15, 0xFFFF55);
        graphics.drawString(font, "Available gamerules", center - 170, TOP - 15, 0xFFFFFF);
        graphics.enableScissor(center - 300, TOP - 2, center - 188, height - 36);
        for (int i = 0; i < Math.min(visibleRows(), mods.size() - Math.min(modScrollOffset, maxModScroll())); i++) {
            graphics.drawString(font, mods.get(modScrollOffset + i), center - 296, TOP + i * ROW + 6, 0xFFCCCCCC);
        }
        graphics.disableScissor();
        graphics.enableScissor(center - 180, TOP - 2, center + 140, height - 36);
        for (int i = 0; i < Math.min(visibleRows(), available.size() - Math.min(scrollOffset, maxScroll())); i++) {
            String item = available.get(scrollOffset + i);
            graphics.drawString(font, item.substring(0, item.indexOf('=')), center - 166, TOP + i * ROW + 6, 0xFFDDDDDD);
        }
        graphics.disableScissor();
    }
    @Override public boolean isPauseScreen() { return false; }
}
