package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;\nimport net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = DiabolicalDefaultGamerules.MOD_ID, dist = Dist.CLIENT)
public final class ClientEditorHooks {
    public ClientEditorHooks(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new GameruleEditorScreen(parent));
        NeoForge.EVENT_BUS.addListener(this::onScreenInit);
    }

    private void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen) && !(event.getScreen() instanceof PauseScreen)) return;

        Button modsButton = null;
        for (var listener : event.getListenersList()) {
            if (listener instanceof Button button && button.getMessage().getString().equalsIgnoreCase("Mods")) {
                modsButton = button;
                break;
            }
        }
        if (modsButton == null) return;

        int y = event.getScreen() instanceof TitleScreen
                ? modsButton.getY() - 24
                : modsButton.getY() + modsButton.getHeight() + 4;
        int x = modsButton.getX();
        int w = modsButton.getWidth();
        event.addListener(Button.builder(Component.literal("Diabolical Editor"), button ->
                event.getScreen().getMinecraft().setScreen(new GameruleEditorScreen(event.getScreen())))
                .bounds(x, y, w, modsButton.getHeight()).build());
    }
}
