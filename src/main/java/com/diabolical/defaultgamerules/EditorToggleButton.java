package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    // 12x12 pixel-art sprites. 0 = transparent, 1 = base color, 2 = highlight.
    private static final String[] CHECKMARK_PIXELS = {
            "000000000000",
            "000000000011",
            "000000000122",
            "000000001220",
            "000000012200",
            "000000122000",
            "100001220000",
            "210012200000",
            "221122000000",
            "022220000000",
            "001100000000",
            "000000000000"
    };
    private static final String[] X_PIXELS = {
            "110000000011",
            "211000000112",
            "021100001120",
            "002110011200",
            "000211122000",
            "000022220000",
            "000022220000",
            "000211122000",
            "002110011200",
            "021100001120",
            "211000000112",
            "110000000011"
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

        drawPixelIcon(graphics, value, getX() + getWidth() / 2 - 6, getY() + getHeight() / 2 - 6);
    }

    private void drawPixelIcon(GuiGraphics graphics, boolean value, int x, int y) {
        String[] pixels = value ? CHECKMARK_PIXELS : X_PIXELS;

        // Draw a one-pixel black outline around every opaque sprite pixel.
        for (int row = 0; row < pixels.length; row++) {
            for (int column = 0; column < pixels[row].length(); column++) {
                if (pixels[row].charAt(column) == '0') continue;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int outlineX = column + dx;
                        int outlineY = row + dy;
                        // Treat pixels beyond the sprite bounds as transparent so the
                        // outline also wraps the outermost icon pixels.
                        boolean outsideSprite = outlineX < 0 || outlineX >= 12
                                || outlineY < 0 || outlineY >= 12;
                        if (outsideSprite || pixels[outlineY].charAt(outlineX) == '0') {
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
                int color = value
                        ? blendColor(0xFFB2FFC3, 0xFF238B45, row / 11.0)
                        : blendColor(0xFFFFA3AA, 0xFF8F1722, (row + column) / 22.0);
                graphics.fill(x + column, y + row, x + column + 1, y + row + 1, color);
            }
        }
    }

    private static int blendColor(int start, int end, double amount) {
        amount = Math.max(0.0, Math.min(1.0, amount));
        int alpha = (int) (((start >>> 24) & 0xFF) * (1.0 - amount)
                + ((end >>> 24) & 0xFF) * amount);
        int red = (int) (((start >>> 16) & 0xFF) * (1.0 - amount)
                + ((end >>> 16) & 0xFF) * amount);
        int green = (int) (((start >>> 8) & 0xFF) * (1.0 - amount)
                + ((end >>> 8) & 0xFF) * amount);
        int blue = (int) ((start & 0xFF) * (1.0 - amount) + (end & 0xFF) * amount);
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    @Override
    public void renderString(GuiGraphics graphics, net.minecraft.client.gui.Font font, int color) {
        // The switch draws its own outlined 12x12 pixel-art state icon after rendering its background.
    }
}
