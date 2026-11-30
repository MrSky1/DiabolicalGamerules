package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = DiabolicalDefaultGamerules.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEditorHooks {
    private static final String EDITOR_LABEL = "Diabolical Gamerules Editor";

    private ClientEditorHooks() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ModList.get().getModContainerById(DiabolicalDefaultGamerules.MOD_ID).ifPresent(container ->
                    container.registerExtensionPoint(IConfigScreenFactory.class,
                            (mod, parent) -> {
                                if (Minecraft.getInstance().getConnection() != null) {
                                    ClientEditorHandler.prepareServerEditor(parent);
                                    NetworkHandler.requestServerEditor();
                                }
                                return new GameruleEditorScreen(parent);
                            }));
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientEditorHooks::onScreenInit);
        });
    }

    private static void onScreenInit(ScreenEvent.Init.Post event) {
        boolean titleScreen = event.getScreen() instanceof net.minecraft.client.gui.screens.TitleScreen;
        boolean pauseScreen = event.getScreen() instanceof net.minecraft.client.gui.screens.PauseScreen;
        if (!titleScreen && !pauseScreen
                && (Minecraft.getInstance().getConnection() == null || !hasTrackedModsButton(event))) return;
        if (!GameruleDefaults.gameruleEditorButtonsVisible()) return;

        AbstractWidget modsButton = findModsButton(event);
        if (modsButton == null) return;

        int editorX = modsButton.getX();
        int editorY = modsButton.getY() + modsButton.getHeight() + 4;
        int editorWidth = modsButton.getWidth();
        int editorHeight = modsButton.getHeight();

        // On the title screen, fit the Editor into the actual gap between
        // Mods and the next row of buttons. Some menu layouts place Options
        // and Quit Game immediately below Mods, so a full-height Editor would
        // overlap them.
        if (titleScreen) {
            Integer nextRowY = findNextWidgetRowY(event, modsButton, editorX, editorWidth);
            if (nextRowY != null) {
                int availableHeight = nextRowY - editorY - 4;
                if (availableHeight < 20) return;
                editorHeight = Math.min(editorHeight, availableHeight);
            }
        }

        // Reflow the complete column below Mods. Moving only the first
        // overlapping widget would push it into the next button.
        if (pauseScreen || (!titleScreen && Minecraft.getInstance().getConnection() != null)) {
            reflowPauseMenuColumn(event, modsButton, editorX, editorY, editorWidth, editorHeight);
        }

        event.addListener(new AnimatedEditorButton(editorX, editorY, editorWidth, editorHeight,
                Component.literal(EDITOR_LABEL),
                button -> ClientEditorHandler.openFromMenu(event.getScreen())));
    }

    private static boolean hasTrackedModsButton(ScreenEvent.Init.Post event) {
        for (var listener : event.getScreen().children()) {
            if (listener instanceof AbstractWidget widget && ModsButtonTracker.isTracked(widget)) return true;
        }
        return false;
    }

    private static void reflowPauseMenuColumn(
            ScreenEvent.Init.Post event,
            AbstractWidget modsButton,
            int editorX,
            int editorY,
            int editorWidth,
            int editorHeight
    ) {
        java.util.List<AbstractWidget> below = new java.util.ArrayList<>();
        int modsBottom = modsButton.getY() + modsButton.getHeight();

        for (var listener : event.getScreen().children()) {
            if (!(listener instanceof AbstractWidget widget) || widget == modsButton) continue;
            boolean overlapsColumn = widget.getX() < editorX + editorWidth
                    && widget.getX() + widget.getWidth() > editorX;
            if (overlapsColumn && widget.getY() >= modsBottom) below.add(widget);
        }

        below.sort(java.util.Comparator.comparingInt(AbstractWidget::getY));
        if (below.isEmpty()) return;

        int totalWidgetHeight = editorHeight;
        for (AbstractWidget widget : below) totalWidgetHeight += widget.getHeight();

        int startY = editorY + editorHeight;
        int bottomMargin = 32;
        int availableGap = event.getScreen().height - bottomMargin - startY - totalWidgetHeight;
        int gap = Math.max(0, Math.min(4, availableGap / (below.size() + 1)));

        int nextY = startY + gap;
        for (AbstractWidget widget : below) {
            widget.setY(nextY);
            nextY += widget.getHeight() + gap;
        }
    }

    private static AbstractWidget findModsButton(ScreenEvent.Init.Post event) {
        for (var listener : event.getScreen().children()) {
            if (listener instanceof AbstractWidget widget && ModsButtonTracker.isTracked(widget)) {
                return widget;
            }
        }
        return null;
    }

    private static Integer findNextWidgetRowY(
            ScreenEvent.Init.Post event,
            AbstractWidget modsButton,
            int editorX,
            int editorWidth
    ) {
        int modsBottom = modsButton.getY() + modsButton.getHeight();
        Integer nextRowY = null;

        for (var listener : event.getScreen().children()) {
            if (!(listener instanceof AbstractWidget widget) || widget == modsButton) continue;
            boolean overlapsColumn = widget.getX() < editorX + editorWidth
                    && widget.getX() + widget.getWidth() > editorX;
            if (!overlapsColumn || widget.getY() < modsBottom) continue;
            if (nextRowY == null || widget.getY() < nextRowY) nextRowY = widget.getY();
        }
        return nextRowY;
    }
}
