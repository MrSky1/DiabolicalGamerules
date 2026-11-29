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

        // First identify the controls by their localized names when available.
        for (var listener : event.getScreen().children()) {
            if (!(listener instanceof AbstractWidget widget)) continue;
            String label = widget.getMessage().getString();
            if (label.equals(languageLabel) || label.equals(accessibilityLabel)) {
                utilityButtons.add(widget);
            }
        }

        // Icon-only replacements have no useful label. In that case, locate
        // the small controls at the far left and right edges of the title
        // screen. Do not assume they are near the bottom: custom menu layouts
        // and cropped/resized layouts can place them elsewhere.
        if (utilityButtons.size() != 2) {
            utilityButtons.clear();
            int screenWidth = event.getScreen().width;
            AbstractWidget leftButton = null;
            AbstractWidget rightButton = null;

            for (var listener : event.getScreen().children()) {
                if (!(listener instanceof AbstractWidget widget) || widget == null) continue;
                if (widget.getWidth() > 64 || widget.getHeight() > 64) continue;

                if (widget.getX() <= screenWidth / 4
                        && (leftButton == null || widget.getX() < leftButton.getX())) {
                    leftButton = widget;
                }
                if (widget.getX() + widget.getWidth() >= screenWidth * 3 / 4
                        && (rightButton == null
                        || widget.getX() + widget.getWidth() > rightButton.getX() + rightButton.getWidth())) {
                    rightButton = widget;
                }
            }

            if (leftButton != null && rightButton != null && leftButton != rightButton) {
                utilityButtons.add(leftButton);
                utilityButtons.add(rightButton);
            }
        }

        // Use the exact same top Y coordinate as the Editor button, as
        // requested, rather than centering based on each widget's height.
        for (AbstractWidget widget : utilityButtons) {
            widget.setY(editorY);
        }
    }
}
