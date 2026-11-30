package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    // 24x24 pixel-art sprites, scaled to fit the 16x16 interior of each toggle.
    // 0 = transparent, 1 = base color, 2 = highlight.
    private static final String[] CHECKMARK_PIXELS = {
            "000000000000000000000000",
            "000000000000000000000000",
            "000000000000000000001111",
            "000000000000000000001111",
            "000000000000000000112222",
            "000000000000000000112222",
            "000000000000000011222200",
            "000000000000000011222200",
            "000000000000001122220000",
            "000000000000001122220000",
            "000000000000112222000000",
            "000000000000112222000000",
            "110000000011222200000000",
            "110000000011222200000000",
            "221100001122220000000000",
            "221100001122220000000000",
            "222211112222000000000000",
            "222211112222000000000000",
            "002222222200000000000000",
            "002222222200000000000000",
            "000011110000000000000000",
            "000011110000000000000000",
            "000000000000000000000000",
            "000000000000000000000000"
    };
    private static final String[] X_PIXELS = {
            "111100000000000000001111",
            "111100000000000000001111",
            "221111000000000000111122",
            "221111000000000000111122",
            "002211110000000011112200",
            "002211110000000011112200",
            "000022111100001111220000",
            "000022111100001111220000",
            "000000221111112222000000",
            "000000221111112222000000",
            "000000002222222200000000",
            "000000002222222200000000",
            "000000002222222200000000",
            "000000002222222200000000",
            "000000221111112222000000",
            "000000221111112222000000",
            "000022111100001111220000",
            "000022111100001111220000",
            "002211110000000011112200",
            "002211110000000011112200",
            "221111000000000000111122",
            "221111000000000000111122",
            "111100000000000000001111",
            "111100000000000000001111"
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
        // Render a 24x24 sprite into the button's 16x16 interior.
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(2.0F / 3.0F, 2.0F / 3.0F, 1.0F);

        // Draw a one-source-pixel black outline, including beyond the sprite edges.
        for (int row = 0; row < 24; row++) {
            for (int column = 0; column < 24; column++) {
                if (pixels[row].charAt(column) == '0') continue;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int outlineX = column + dx;
                        int outlineY = row + dy;
                        boolean outsideSprite = outlineX < 0 || outlineX >= 24
                                || outlineY < 0 || outlineY >= 24;
                        if (outsideSprite || pixels[outlineY].charAt(outlineX) == '0') {
                            graphics.fill(outlineX, outlineY, outlineX + 1, outlineY + 1, 0xFF000000);
                        }
                    }
                }
            }
        }

        // Six discrete shades: light-to-dark green vertically, light-to-dark red diagonally.
        int[] checkGradient = {
                0xFFB2FFC3, 0xFF8FE6A2, 0xFF6DCD82,
                0xFF4BB462, 0xFF32994D, 0xFF238B45
        };
        int[] xGradient = {
                0xFFFFA3AA, 0xFFEF7E88, 0xFFDF5967,
                0xFFC83C4B, 0xFFAB2937, 0xFF8F1722
        };

        for (int row = 0; row < 24; row++) {
            for (int column = 0; column < 24; column++) {
                if (pixels[row].charAt(column) == '0') continue;
                int step = value ? row * 5 / 23 : (row + column) * 5 / 46;
                int color = value ? checkGradient[step] : xGradient[step];
                graphics.fill(column, row, column + 1, row + 1, color);
            }
        }
        graphics.pose().popPose();
    }

    @Override
    public void renderString(GuiGraphics graphics, net.minecraft.client.gui.Font font, int color) {
        // The switch draws its own outlined pixel-art state icon.
    }
}
