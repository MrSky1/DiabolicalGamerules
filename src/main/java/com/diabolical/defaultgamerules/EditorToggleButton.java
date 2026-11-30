package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    private final java.util.function.BooleanSupplier enabled;

    public EditorToggleButton(int x, int y, int width, int height, OnPress onPress,
                              java.util.function.BooleanSupplier enabled) {
        this(x, y, width, height, onPress, enabled, null);
    }

    public EditorToggleButton(int x, int y, int width, int height, OnPress onPress,
                              java.util.function.BooleanSupplier enabled, String description) {
        super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
        this.enabled = enabled;
        if (description != null) setTooltip(Tooltip.create(Component.literal(description)));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        boolean value = enabled.getAsBoolean();
        boolean hovered = isHovered();

        // Softer backgrounds pair with brighter, medium-toned state text.
        int fillColor = value ? (hovered ? 0xFFB8F0C3 : 0xFFA5E9B3)
                : (hovered ? 0xFFFFD0D3 : 0xFFFFC0C4);
        int textColor = value ? 0xFF26743B : 0xFFB43B46;

        graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + getHeight() - 2, fillColor);
        graphics.renderOutline(getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4, 0xFF000000);

        Component label = Component.literal(value ? "On" : "Off");
        graphics.drawCenteredString(Minecraft.getInstance().font, label,
                getX() + getWidth() / 2,
                getY() + (getHeight() - 9) / 2,
                textColor);
    }
}
