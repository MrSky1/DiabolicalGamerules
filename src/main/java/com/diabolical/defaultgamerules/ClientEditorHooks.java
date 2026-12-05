package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Tooltip;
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
        int editorGap = pauseScreen ? 4 : 2;
        int editorY = modsButton.getY() + modsButton.getHeight() + editorGap;
        int editorWidth = modsButton.getWidth();
        int editorHeight = modsButton.getHeight();

        // Insert the Editor as its own row. Reposition complete rows below
        // Mods while preserving the horizontal arrangement of each row.
        reflowMenuRows(event, modsButton, editorX, editorY, editorWidth, editorHeight);

        AnimatedEditorButton editorButton = new AnimatedEditorButton(editorX, editorY, editorWidth, editorHeight,
                Component.literal(EDITOR_LABEL),
                button -> ClientEditorHandler.openFromMenu(event.getScreen()));

        if (pauseScreen && Minecraft.getInstance().player != null
                && !Minecraft.getInstance().player.hasPermissions(2)) {
            editorButton.active = false;
            editorButton.setTooltip(Tooltip.create(Component.literal(
                    "No permissions to edit the gamerules in this world"
            ).withStyle(ChatFormatting.RED)));
        }

        event.addListener(editorButton);
    }

    private static boolean hasTrackedModsButton(ScreenEvent.Init.Post event) {
        for (var listener : event.getScreen().children()) {
            if (listener instanceof AbstractWidget widget && ModsButtonTracker.isTracked(widget)) return true;
        }
        return false;
    }

    private static void reflowMenuRows(
            ScreenEvent.Init.Post event,
            AbstractWidget modsButton,
            int editorX,
            int editorY,
            int editorWidth,
            int editorHeight
    ) {
        java.util.Map<Integer, java.util.List<AbstractWidget>> rows = new java.util.TreeMap<>();
        int modsBottom = modsButton.getY() + modsButton.getHeight();

        for (var listener : event.getScreen().children()) {
            // Only reposition actual buttons. Title-screen labels and other
            // non-button widgets (including the vanilla copyright notice) must
            // remain at the positions assigned by Minecraft.
            if (!(listener instanceof net.minecraft.client.gui.components.AbstractButton button)) continue;
            // Minecraft implements the copyright notice as a PlainTextButton.
            // It is technically an AbstractButton, but it is not part of the
            // menu layout and must stay anchored to the bottom of the screen.
            if (button instanceof net.minecraft.client.gui.components.PlainTextButton) continue;

            AbstractWidget widget = button;
            if (widget == modsButton) continue;

            // Reflow the entire row, not just widgets inside the Mods button's
            // horizontal bounds. Language and Accessibility sit beside the
            // Options/Quit row and must move with those buttons.
            if (widget.getY() < modsBottom) continue;
            rows.computeIfAbsent(widget.getY(), ignored -> new java.util.ArrayList<>()).add(widget);
        }

        if (rows.isEmpty()) return;

        int totalRowHeight = 0;
        for (java.util.List<AbstractWidget> row : rows.values()) {
            int rowHeight = 0;
            for (AbstractWidget widget : row) rowHeight = Math.max(rowHeight, widget.getHeight());
            totalRowHeight += rowHeight;
        }

        int nextY = editorY + editorHeight;
        int bottomMargin = 32;
        int availableGap = event.getScreen().height - bottomMargin - nextY - totalRowHeight;
        int maxGap = 4;
        int gap = Math.max(0, Math.min(maxGap, availableGap / (rows.size() + 1)));

        nextY += gap;
        for (java.util.List<AbstractWidget> row : rows.values()) {
            int rowHeight = 0;
            int originalY = row.get(0).getY();
            for (AbstractWidget widget : row) {
                rowHeight = Math.max(rowHeight, widget.getHeight());
                widget.setY(nextY + (widget.getY() - originalY));
            }
            nextY += rowHeight + gap;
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

}
