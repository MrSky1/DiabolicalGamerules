package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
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
        if (!(event.getScreen() instanceof net.minecraft.client.gui.screens.TitleScreen)
                && !(event.getScreen() instanceof net.minecraft.client.gui.screens.PauseScreen)) return;

        if (!GameruleDefaults.gameruleEditorButtonsVisible()) return;

        boolean pauseMenu = event.getScreen() instanceof net.minecraft.client.gui.screens.PauseScreen;
        AbstractWidget modsButton = null;
        String modsLabel = Component.translatable("fml.menu.mods").getString();
        for (GuiEventListener listener : event.getScreen().children()) {
            if (listener instanceof AbstractWidget widget
                    && widget instanceof Button
                    && (widget.getMessage().getString().equals(modsLabel)
                    || widget.getMessage().getString().equals("Mods"))) {
                modsButton = widget;
                break;
            }
        }

        // Insert the shortcut into the existing centered button column and move
        // the affected buttons down to make room without overlapping them.
        if (modsButton == null) return;
        int modsY = modsButton.getY();
        int columnLeft = modsButton.getX();
        int columnRight = columnLeft + modsButton.getWidth();
        for (GuiEventListener listener : event.getScreen().children()) {
            if (!(listener instanceof AbstractWidget widget) || widget == modsButton) continue;

            int widgetLeft = widget.getX();
            int widgetRight = widgetLeft + widget.getWidth();
            boolean overlapsButtonColumn = widgetLeft < columnRight && widgetRight > columnLeft;
            // Keep the Mods button in place and insert the editor directly
            // beneath it in both menus.
            boolean isAtOrBelowInsertionPoint = widget.getY() > modsY;

            if (overlapsButtonColumn && isAtOrBelowInsertionPoint) {
                widget.setY(widget.getY() + 24);
            }
        }

        int editorY = modsY + 24;
        event.addListener(new AnimatedEditorButton(modsButton.getX(), editorY,
                modsButton.getWidth(), modsButton.getHeight(),
                Component.literal("Diabolical Gamerules Editor"),
                button -> ClientEditorHandler.openFromMenu(event.getScreen())));
    }
}
