package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    // 16x16 pixel-art sprites. 0 = transparent, 1 = base color, 2 = highlight.
    private static final String[] CHECKMARK_PIXELS = {
            "0000000000000000",
            "0000000000000000",
            "0000000000000011",
            "0000000000000112",
            "0000000000001122",
            "0000000000011220",
            "0000000000112200",
            "1000000001122000",
            "2100000011220000",
            "2210000112200000",
            "0221001122000000",
            "0022112200000000",
            "0001222000000000",
            "0000110000000000",
            "0000000000000000",
            "0000000000000000"
    };
    private static final String[] X_PIXELS = {
            "1100000000000011",
            "2110000000000112",
            "0211000000001120",
            "0021100000011200",
            "0002110000112000",
            "0000211001120000",
            "0000021112200000",
            "0000002222000000",
            "0000002222000000",
            "0000022111200000",
            "0000211002112000",
            "0002110000021100",
            "0021100000002110",
            "0211000000000211",
            "2110000000000112",
            "1100000000000011"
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

        drawPixelIcon(graphics, value, getX() + getWidth() / 2 - 8, getY() + getHeight() / 2 - 8);
    }

    private void drawPixelIcon(GuiGraphics graphics, boolean value, int x, int y) {
        String[] pixels = value ? CHECKMARK_PIXELS : X_PIXELS;
        int baseColor = value ? 0xFF55D978 : 0xFFE34C58;
        int highlightColor = value ? 0xFFB2FFC3 : 0xFFFFA3AA;

        // Draw a one-pixel black outline around every opaque sprite pixel.
        for (int row = 0; row < pixels.length; row++) {
            for (int column = 0; column < pixels[row].length(); column++) {
                if (pixels[row].charAt(column) == '0') continue;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int outlineX = column + dx;
                        int outlineY = row + dy;
                        if (outlineX < 0 || outlineX >= 16 || outlineY < 0 || outlineY >= 16) continue;
                        if (pixels[outlineY].charAt(outlineX) == '0') {
                            graphics.fill(x + outlineX, y + outlineY,
                                    x + outlineX + 1, y + outlineY + 1, 0xFF000000);
                        }
                    }
                }
            }
        }

        // Draw the colored sprite over the outline.
        for (int row = 0; row < pixels.length; row++) {
            for (int column = 0; column < pixels[row].length(); column++) {
                char pixel = pixels[row].charAt(column);
                if (pixel == '0') continue;
                int color = pixel == '2' ? highlightColor : baseColor;
                graphics.fill(x + column, y + row, x + column + 1, y + row + 1, color);
            }
        }
    }

    @Override
    public void renderString(GuiGraphics graphics, net.minecraft.client.gui.Font font, int color) {
        // The switch draws its own outlined 16x16 pixel-art state icon after rendering its background.
    }
}
