package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;

public final class ClientEditorHandler {
    private ClientEditorHandler() {}

    public static void updateSaveResult(boolean success) {
        if (Minecraft.getInstance().screen instanceof GameruleEditorScreen screen) {
            screen.setSaveResult(success);
        }
    }

    public static void openServerEditor(String snapshot) {
        Minecraft.getInstance().setScreen(new GameruleEditorScreen(Minecraft.getInstance().screen, snapshot));
    }
}
