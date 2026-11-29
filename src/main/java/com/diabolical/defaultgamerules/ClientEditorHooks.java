package com.diabolical.defaultgamerules;

import java.util.ArrayList;
import java.util.List;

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
        if (!titleScreen && !pauseScreen) return;

        // Do not touch the vanilla layout unless the editor can actually be
        // inserted. This also restores the normal Language/Accessibility row
        // automatically whenever the screen is rebuilt with this option off.
        if (!GameruleDefaults.gameruleEditorButtonsVisible()) return;

        AbstractWidget modsButton = findModsButton(event);
        if (modsButton == null) return;

        int editorX = modsButton.getX();
        int editorY = modsButton.getY() + modsButton.getHeight() + 4;
        int editorWidth = modsButton.getWidth();
        int editorHeight = modsButton.getHeight();

        // Make room below Mods by moving every overlapping-column widget at or
        // below the insertion point. No dependency on Report Bugs / Feedback,
        // or on a specific vanilla Button subclass, is required.
        for (var listener : event.getScreen().children()) {
            if (!(listener instanceof AbstractWidget widget) || widget == modsButton) continue;
            boolean overlapsColumn = widget.getX() < editorX + editorWidth
                    && widget.getX() + widget.getWidth() > editorX;
            if (overlapsColumn && widget.getY() >= editorY) {
                widget.setY(widget.getY() + editorHeight + 4);
            }
        }

        if (titleScreen) {
            alignTitleScreenUtilityButtons(event, editorX, editorY, editorWidth, editorHeight);
        }

        event.addListener(new AnimatedEditorButton(editorX, editorY, editorWidth, editorHeight,
                Component.literal(EDITOR_LABEL),
                button -> ClientEditorHandler.openFromMenu(event.getScreen())));
    }

    private static AbstractWidget findModsButton(ScreenEvent.Init.Post event) {
        String translatedLabel = Component.translatable("fml.menu.mods").getString();
        for (var listener : event.getScreen().children()) {
            if (listener instanceof AbstractWidget widget) {
                String label = widget.getMessage().getString();
                if (label.equals(translatedLabel) || label.equals("Mods")) return widget;
            }
        }
        return null;
    }

    private static void alignTitleScreenUtilityButtons(ScreenEvent.Init.Post event,
                                                        int editorX, int editorY,
                                                        int editorWidth, int editorHeight) {
        List<AbstractWidget> utilityButtons = new ArrayList<>();
        String languageLabel = Component.translatable("options.language").getString();
        String accessibilityLabel = Component.translatable("narrator.button.accessibility").getString();

        for (var listener : event.getScreen().children()) {
            if (!(listener instanceof AbstractWidget widget)) continue;
            String label = widget.getMessage().getString();
            if (label.equals(languageLabel) || label.equals(accessibilityLabel)) {
                utilityButtons.add(widget);
            }
        }

        // Prefer the actual localized controls. Some menu-mod combinations
        // replace their labels with icon-only widgets, so retain a conservative
        // bottom-corner fallback when exactly two compact controls are present.
        if (utilityButtons.size() != 2) {
            utilityButtons.clear();
            int screenBottom = event.getScreen().height;
            int screenWidth = event.getScreen().width;
            for (var listener : event.getScreen().children()) {
                if (!(listener instanceof AbstractWidget widget)) continue;

                // The title-screen Language and Accessibility controls can be
                // rendered as larger icon buttons (e.g. by other menu mods).
                // Identify the pair by their outer-corner placement instead
                // of assuming the vanilla 20x20 dimensions.
                boolean compact = widget.getWidth() <= 48 && widget.getHeight() <= 48;
                boolean nearBottom = widget.getY() >= screenBottom - 64;
                boolean atLeftEdge = widget.getX() <= screenWidth / 4;
                boolean atRightEdge = widget.getX() + widget.getWidth() >= screenWidth * 3 / 4;
                if (compact && nearBottom && (atLeftEdge || atRightEdge)) {
                    utilityButtons.add(widget);
                }
            }
        }

        // Keep their horizontal positions and align their vertical centers
        // with the Editor button.
        if (utilityButtons.size() == 2) {
            for (AbstractWidget widget : utilityButtons) {
                widget.setY(editorY + (editorHeight - widget.getHeight()) / 2);
            }
        }
    }
}
