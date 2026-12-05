package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ClientEditorHandler {
    private static Screen pendingParent;

    private ClientEditorHandler() {}

    public static void prepareServerEditor(Screen parent) {
        pendingParent = parent;
    }

    public static void openFromMenu(Screen parent) {
        pendingParent = parent;
        if (Minecraft.getInstance().getConnection() != null) {
            NetworkHandler.requestServerEditor();
        }
        Minecraft.getInstance().setScreen(new GameruleEditorScreen(parent));
    }

    public static void updateSaveResult(int resultCode, boolean rainbowOutline, boolean animatedText, boolean buttonsVisible) {
        GameruleDefaults.updateRuntimeMenuEffects(rainbowOutline, animatedText);
        GameruleDefaults.updateRuntimeEditorButtonsVisible(buttonsVisible);
        if (resultCode == 2) pendingParent = null;
        if (Minecraft.getInstance().screen instanceof GameruleEditorScreen screen) {
            screen.setSaveResult(resultCode);
        }
    }

    public static void openServerEditor(String snapshot) {
        Screen parent = pendingParent != null ? pendingParent : Minecraft.getInstance().screen;
        pendingParent = null;
        Minecraft.getInstance().setScreen(new GameruleEditorScreen(parent, snapshot));
    }
}
