package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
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
            NeoForge.EVENT_BUS.addListener(ClientEditorHooks::onScreenInit);
        });
    }

    private static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof net.minecraft.client.gui.screens.TitleScreen)
                && !(event.getScreen() instanceof net.minecraft.client.gui.screens.PauseScreen)) return;

        if (!GameruleDefaults.gameruleEditorButtonsVisible()) return;

        // Keep the shortcut independent of vanilla's changing menu-button layout.
        int x = 8;
        int y = 8;
        event.addListener(new AnimatedEditorButton(x, y, 104, 20,
                Component.literal("Diabolical Editor"),
                button -> ClientEditorHandler.openFromMenu(event.getScreen())));
    }
}
