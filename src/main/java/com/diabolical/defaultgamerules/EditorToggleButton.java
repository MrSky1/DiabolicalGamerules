package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    private static final String[] CHECKMARK_PIXELS = {
            "0000001",
            "0000011",
            "0000110",
            "1001100",
            "1111000",
            "0110000",
            "0100000"
    };
    private static final String[] X_PIXELS = {
            "1000001",
            "0100010",
            "0010100",
            "0001000",
            "0010100",
            "0100010",
            "1000001"
    };

    private final java.util.function.BooleanSupplier enabled;

    public EditorToggleButton(int x, int y, int width, int height, boolean initial, OnPress onPress,
                              java.util.function.BooleanSupplier enabled) {
        this(x, y, width, height, initial, onPress, enabled, null);
    }

    public EditorToggleButton(int x, int y, int width, int height, boolean initial, OnPress onPress,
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
        int fillColor = value ? (hovered ? 0xFF2BA653 : 0xFF238B45)
                : (hovered ? 0xFFD43A45 : 0xFFB52B35);
        graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + getHeight() - 2, fillColor);
        graphics.renderOutline(getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4, 0xFF000000);

        drawPixelIcon(graphics, value, getX() + getWidth() / 2 - 7, getY() + getHeight() / 2 - 7);
    }

    private void drawPixelIcon(GuiGraphics graphics, boolean value, int x, int y) {
        String[] pixels = value ? CHECKMARK_PIXELS : X_PIXELS;
        int color = value ? 0xFF7CFF9A : 0xFFFF8585;
        // Draw a chunky 7x7, two-pixel-per-cell icon to match Minecraft's pixel art.
        for (int row = 0; row < pixels.length; row++) {
            for (int column = 0; column < pixels[row].length(); column++) {
                if (pixels[row].charAt(column) == '1') {
                    graphics.fill(x + column * 2, y + row * 2,
                            x + column * 2 + 2, y + row * 2 + 2, color);
                }
            }
        }
    }

    @Override
    public void renderString(GuiGraphics graphics, net.minecraft.client.gui.Font font, int color) {
        // The switch draws its own pixel-art state icon after rendering its background.
    }
}
