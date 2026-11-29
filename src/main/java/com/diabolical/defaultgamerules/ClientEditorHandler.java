package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;

public final class ClientEditorHandler {
    private ClientEditorHandler() {}

    public static void openFromMenu(net.minecraft.client.gui.screens.Screen parent) {
        if (Minecraft.getInstance().getConnection() != null) {
            NetworkHandler.requestServerEditor();
        }
        Minecraft.getInstance().setScreen(new GameruleEditorScreen(parent));
    }

    public static void updateSaveResult(boolean success, boolean rainbowOutline, boolean animatedText) {\n        GameruleDefaults.updateRuntimeMenuEffects(rainbowOutline, animatedText);
        if (Minecraft.getInstance().screen instanceof GameruleEditorScreen screen) {
            screen.setSaveResult(success);
        }
    }

    public static void openServerEditor(String snapshot) {
        Minecraft.getInstance().setScreen(new GameruleEditorScreen(Minecraft.getInstance().screen, snapshot));
    }
}
