package com.diabolical.defaultgamerules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameRules;

/** Scrollable registered-gamerule picker with owning-mod jump navigation. */
public final class GameruleSelectionScreen extends Screen {
    private static final String CUSTOM_PANORAMA_PATH = "textures/gui/title/background/panorama/panorama";
    private final GameruleEditorScreen parent;
    private PanoramaRenderer customPanorama;
    private long lastPanoramaRenderNanos = -1L;
    private final List<String> available = new ArrayList<>();
    private final List<String> mods = new ArrayList<>();
    private int scrollOffset, modScrollOffset;
    private float listScrollbarHover, modScrollbarHover;
    private boolean listScrollbarHovered, modScrollbarHovered;
    private int draggingScrollbar;
    private double scrollbarDragOffset;
    private static final int TOP = 62, ROW = 26;

    public GameruleSelectionScreen(GameruleEditorScreen parent, Map<String, String> existing) {
        super(Component.literal("Add Gamerule"));
        this.parent = parent;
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
        available.sort(Comparator
                .comparing((String v) -> !namespace(v).equals("minecraft"))
                .thenComparing(GameruleSelectionScreen::namespace)
                .thenComparing(GameruleSelectionScreen::path));
        TreeSet<String> groups = new TreeSet<>();
        for (String item : available) { String mod = namespace(item); if (!mod.equals(DiabolicalDefaultGamerules.MOD_ID)) groups.add(mod); }
        mods.addAll(groups);
        mods.sort((first, second) -> {
            if (first.equals("minecraft") != second.equals("minecraft")) return first.equals("minecraft") ? -1 : 1;
            return first.compareTo(second);
        });
    }

    private static String namespace(String item) {
        String id = item.substring(0, item.indexOf('='));
        return id.substring(0, id.indexOf(':'));
    }
    private static String path(String item) {
        String id = item.substring(0, item.indexOf('='));
        return id.substring(id.indexOf(':') + 1);
    }
    /** List rows contain a mod heading followed by that mod's available gamerules. */
    private List<String> displayRows() {
        List<String> rows = new ArrayList<>();
        String previousMod = null;
        for (String item : available) {
            String mod = namespace(item);
            if (!mod.equals(previousMod)) {
                rows.add("#" + mod);
                previousMod = mod;
            }
            rows.add(item);
        }
        return rows;
    }

    private int sidebarX() { return 12; }
    private boolean showModSidebar() { return mods.size() > 1; }
    private int sidebarWidth() { return showModSidebar() ? Math.min(112, Math.max(64, (width - 48) / 4)) : 0; }
    private int listLeft() { return showModSidebar() ? sidebarX() + sidebarWidth() + 12 : 12; }
    private int listRight() { return showModSidebar() ? width - listLeft() : width - 12; }
    private int listWidth() { return Math.max(80, listRight() - listLeft()); }
    private int listBottom() { return height - 42; }
    private int visibleRows() { return Math.max(1, (listBottom() - TOP) / ROW); }
    private int maxScroll() { return Math.max(0, displayRows().size() - visibleRows()); }
    private int visibleModRows() { return Math.max(1, (listBottom() - TOP) / ROW); }
    private int maxModScroll() { return Math.max(0, mods.size() - visibleModRows()); }

    private int scrollbarX(boolean sidebar) { return sidebar ? sidebarX() + sidebarWidth() - 3 : listRight() + 3; }
    private int scrollbarTop(boolean sidebar) { return TOP; }
    private int scrollbarBottom(boolean sidebar) { return listBottom(); }
    private int scrollbarMax(boolean sidebar) { return sidebar ? maxModScroll() : maxScroll(); }
    private int scrollbarThumbHeight(boolean sidebar) {
        int track = Math.max(1, scrollbarBottom(sidebar) - scrollbarTop(sidebar));
        int content = sidebar ? mods.size() : displayRows().size();
        int visible = visibleRows();
        if (content <= visible) return track;
        return Math.max(14, Math.min(track, track * visible / content));
    }
    private int scrollbarThumbY(boolean sidebar) {
        int top = scrollbarTop(sidebar), track = Math.max(1, scrollbarBottom(sidebar) - top);
        int thumb = scrollbarThumbHeight(sidebar), max = scrollbarMax(sidebar);
        int offset = sidebar ? modScrollOffset : scrollOffset;
        return top + (max == 0 ? 0 : (track - thumb) * offset / max);
    }
    private void renderScrollbar(GuiGraphics graphics, boolean sidebar) {
        if (scrollbarMax(sidebar) <= 0) return;
        int x = scrollbarX(sidebar), y = scrollbarThumbY(sidebar), h = scrollbarThumbHeight(sidebar);
        float hover = sidebar ? modScrollbarHover : listScrollbarHover;
        int trackWidth = Math.round(4.0F + 3.0F * hover);
        int thumbWidth = Math.round(4.0F + 3.0F * hover);
        int centerX = x;
        // Expand the semi-transparent track and solid white thumb together on hover.
        graphics.fill(centerX - trackWidth / 2, scrollbarTop(sidebar),
                centerX - trackWidth / 2 + trackWidth, scrollbarBottom(sidebar), 0x80000000);
        graphics.fill(centerX - thumbWidth / 2, y, centerX - thumbWidth / 2 + thumbWidth, y + h, 0xFFFFFFFF);
    }
    private boolean scrollbarHovered(double mouseX, double mouseY, boolean sidebar) {
        if (scrollbarMax(sidebar) <= 0) return false;
        int x = scrollbarX(sidebar);
        return mouseX >= x - 6 && mouseX <= x + 6
                && mouseY >= scrollbarTop(sidebar) && mouseY <= scrollbarBottom(sidebar);
    }
    private void setScrollbarFromMouse(boolean sidebar, double mouseY) {
        int top = scrollbarTop(sidebar), track = Math.max(1, scrollbarBottom(sidebar) - top);
        int thumb = scrollbarThumbHeight(sidebar), travel = Math.max(1, track - thumb);
        int desiredTop = (int)Math.round(mouseY - scrollbarDragOffset);
        int position = clamp(desiredTop - top, travel);
        int value = Math.round((float)position / travel * scrollbarMax(sidebar));
        if (sidebar) modScrollOffset = value; else scrollOffset = value;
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
        // Keep the renderer instance across widget rebuilds so scrolling and resizing
        // never reset the panorama's current rotation.
        if (customPanorama == null) {
            customPanorama = hasCompleteCustomPanorama()
                    ? new PanoramaRenderer(new CubeMap(ResourceLocation.fromNamespaceAndPath(
                            DiabolicalDefaultGamerules.MOD_ID, CUSTOM_PANORAMA_PATH)))
                    : null;
        }

        int center = width / 2;
        // A mod jump near the end can exceed the maximum scroll position.
        scrollOffset = clamp(scrollOffset, maxScroll());
        modScrollOffset = clamp(modScrollOffset, maxModScroll());
        List<String> rows = displayRows();
        int count = Math.min(visibleRows(), rows.size() - Math.min(scrollOffset, maxScroll()));
        for (int i = 0; i < count; i++) {
            String item = rows.get(scrollOffset + i);
            if (item.startsWith("#")) continue;
            String id = item.substring(0, item.indexOf('='));
            int buttonWidth = Math.max(60, listWidth() - 24);
            addRenderableWidget(new GamerulePickerButton(listLeft() + (listWidth() - buttonWidth) / 2,
                    TOP + i * ROW + 3, buttonWidth, 20,
                    Component.literal(path(item)), b -> {
                parent.addGamerule(id, item.substring(item.indexOf('=') + 1));
                minecraft.setScreen(parent);
            }));
        }
        int sideCount = showModSidebar() ? Math.min(visibleModRows(), mods.size() - Math.min(modScrollOffset, maxModScroll())) : 0;
        for (int i = 0; i < sideCount; i++) {
            String mod = mods.get(modScrollOffset + i);
            int buttonWidth = Math.max(48, sidebarWidth() - 16);
            addRenderableWidget(new ModJumpButton(sidebarX() + (sidebarWidth() - buttonWidth) / 2,
                    TOP + i * ROW + 3, buttonWidth, 18,
                    Component.literal(fitText(mod, buttonWidth - 12)), b -> jumpToMod(mod)));
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.setScreen(parent))
                .bounds(center - 45, height - 30, 90, 20).build());
    }

    private void jumpToMod(String mod) {
        List<String> rows = displayRows();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).equals("#" + mod)) { scrollOffset = i; break; }
        }
        rebuildWidgets();
    }
    private static int clamp(int v, int max) { return Math.max(0, Math.min(max, v)); }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && scrollbarHovered(mouseX, mouseY, true)) {
            draggingScrollbar = 1;
            modScrollbarHover = 1.0F;
            modScrollbarHovered = true;
            scrollbarDragOffset = mouseY - scrollbarThumbY(true);
            if (mouseY < scrollbarThumbY(true) || mouseY > scrollbarThumbY(true) + scrollbarThumbHeight(true)) {
                scrollbarDragOffset = scrollbarThumbHeight(true) / 2.0;
                setScrollbarFromMouse(true, mouseY);
            }
            return true;
        }
        if (button == 0 && scrollbarHovered(mouseX, mouseY, false)) {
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
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar == 1) { setScrollbarFromMouse(true, mouseY); return true; }
        if (draggingScrollbar == 2) { setScrollbarFromMouse(false, mouseY); return true; }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingScrollbar != 0) { draggingScrollbar = 0; return true; }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override public void tick() {
        // Keep the scrollbar fully expanded for the entire time its thumb/track is being dragged,
        // even if the pointer briefly moves outside the hover detection area.
        // Drag ID 1 is the left mod-sidebar scrollbar; ID 2 is the right gamerule-list scrollbar.
        boolean listHeld = draggingScrollbar == 2;
        boolean modHeld = draggingScrollbar == 1;
        listScrollbarHover += (((listScrollbarHovered || listHeld) ? 1.0F : 0.0F) - listScrollbarHover) * 0.35F;
        modScrollbarHover += (((modScrollbarHovered || modHeld) ? 1.0F : 0.0F) - modScrollbarHover) * 0.35F;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= TOP && mouseY < height - 36) {
            if (mouseX >= sidebarX() && mouseX < listLeft()) modScrollOffset = clamp(modScrollOffset - (int)Math.signum(scrollY) * 3, maxModScroll());
            else if (mouseX >= listLeft() && mouseX < listRight()) scrollOffset = clamp(scrollOffset - (int)Math.signum(scrollY) * 3, maxScroll());
            else return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (customPanorama != null) {
            long now = System.nanoTime();
            if (lastPanoramaRenderNanos < 0L) lastPanoramaRenderNanos = now;
            float frameDeltaTicks = (float) ((now - lastPanoramaRenderNanos) / 1_000_000_000.0 * 20.0);
            lastPanoramaRenderNanos = now;
            customPanorama.render(graphics, width, height, 1.0F,
                    frameDeltaTicks * (float) panoramaScrollSpeed());
        } else {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The list scrollbar is on the right; the mod-sidebar scrollbar is on the left.
        // Keep each hover animation wired to its matching scrollbar.
        listScrollbarHovered = scrollbarHovered(mouseX, mouseY, false) || draggingScrollbar == 2;
        modScrollbarHovered = (showModSidebar() && scrollbarHovered(mouseX, mouseY, true)) || draggingScrollbar == 1;
        renderBackground(graphics, mouseX, mouseY, partialTick);
        if (showModSidebar()) graphics.fill(sidebarX(), TOP - 2, sidebarX() + sidebarWidth(), listBottom(), 0x80000000);
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        graphics.drawCenteredString(font, title, center, 20, 0xFFFFFF);
        graphics.drawCenteredString(font, "Select a gamerule to add", center, 38, 0xAAAAAA);
        if (showModSidebar()) graphics.drawString(font, "Scroll to Mod", sidebarX(), TOP - 15, GameruleDefaults.editorHeadersColor());
        List<String> rows = displayRows();
        int rowStart = Math.min(scrollOffset, maxScroll());
        int count = Math.min(visibleRows(), rows.size() - rowStart);
        graphics.enableScissor(listLeft(), TOP - 2, listRight(), listBottom());
        for (int i = 0; i < count; i++) {
            String item = rows.get(rowStart + i);
            if (item.startsWith("#")) {
                int y = TOP + i * ROW;
                graphics.fill(listLeft(), y + 1, listRight(), y + ROW - 2, 0x88000000);
                Component heading = Component.literal(item.substring(1));
                MarqueeText.draw(graphics, font, heading, listLeft() + 8, y + 8,
                        listWidth() - 16, GameruleDefaults.editorModHeadersColor(), true);
            }
        }
        graphics.disableScissor();
        renderScrollbar(graphics, true);
        if (showModSidebar()) renderScrollbar(graphics, false);

    }
    @Override public boolean isPauseScreen() { return minecraft.hasSingleplayerServer(); }
}
