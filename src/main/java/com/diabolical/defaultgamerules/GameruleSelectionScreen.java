package com.diabolical.defaultgamerules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameRules;

/** Lists registered rules, grouped by the mod namespace that registered them. */
public final class GameruleSelectionScreen extends Screen {
    private final GameruleEditorScreen parent;
    private final Map<String, String> existing;
    private final List<String> available = new ArrayList<>();
    private int page;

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
        available.sort(Comparator.comparing((String v) -> v.substring(0, v.indexOf(':'))).thenComparing(v -> v.substring(v.indexOf(':') + 1)));
    }

    @Override protected void init() {
        int center = width / 2;
        int start = 48;
        int perPage = 10;
        for (int i = page * perPage; i < Math.min(available.size(), (page + 1) * perPage); i++) {
            String item = available.get(i);
            String id = item.substring(0, item.indexOf('='));
            String namespace = id.substring(0, id.indexOf(':'));
            String path = id.substring(id.indexOf(':') + 1);
            addRenderableWidget(Button.builder(Component.literal(namespace + " / " + path), b -> {
                parent.addGamerule(id, item.substring(item.indexOf('=') + 1));
                minecraft.setScreen(parent);
            }).bounds(center - 150, start + (i - page * perPage) * 23, 300, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> { page = Math.max(0, page - 1); rebuildWidgets(); }).bounds(center - 150, height - 34, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> { if ((page + 1) * perPage < available.size()) page++; rebuildWidgets(); }).bounds(center - 55, height - 34, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.setScreen(parent)).bounds(center + 40, height - 34, 110, 20).build());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        graphics.drawCenteredString(font, "Available gamerules grouped by owning mod", width / 2, 34, 0xAAAAAA);
    }
    @Override public boolean isPauseScreen() { return false; }
}
