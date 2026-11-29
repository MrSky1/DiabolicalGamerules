package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    private final java.util.function.BooleanSupplier enabled;

    public EditorToggleButton(int x, int y, int width, int height, boolean initial, OnPress onPress,
                              java.util.function.BooleanSupplier enabled) {
        this(x, y, width, height, initial, onPress, enabled, null);
    }

    public EditorToggleButton(int x, int y, int width, int height, boolean initial, OnPress onPress,
                              java.util.function.BooleanSupplier enabled, String description) {
        super(x, y, width, height, Component.literal(initial ? "On" : "Off"), onPress, DEFAULT_NARRATION);
        this.enabled = enabled;
        if (description != null) setTooltip(Tooltip.create(Component.literal(description)));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        int color = enabled.getAsBoolean() ? 0xFF238B45 : 0xFFB52B35;
        if (isHovered()) color = enabled.getAsBoolean() ? 0xFF2BA653 : 0xFFD43A45;
        graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + getHeight() - 2, color);
        graphics.renderOutline(getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4, 0xFFFFFFFF);
        graphics.drawCenteredString(Minecraft.getInstance().font,
                enabled.getAsBoolean() ? "On" : "Off", getX() + getWidth() / 2, getY() + 6, 0xFFFFFFFF);
    }

    @Override
    public void renderString(GuiGraphics graphics, Font font, int color) {
        // The switch draws its own high-contrast On/Off label after its background.
    }
}
