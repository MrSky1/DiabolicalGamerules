package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    private static final long VALUE_HINT_DELAY_MS = 4000L;
    private static final long VALUE_HINT_ANIMATION_MS = 220L;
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
    private long hoverStartedAt;
    private boolean wasHovered;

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
        long now = System.currentTimeMillis();
        if (hovered && !wasHovered) hoverStartedAt = now;
        wasHovered = hovered;

        int fillColor = value ? (hovered ? 0xFF2BA653 : 0xFF238B45)
                : (hovered ? 0xFFD43A45 : 0xFFB52B35);
        graphics.fill(getX() + 2, getY() + 2, getX() + getWidth() - 2, getY() + getHeight() - 2, fillColor);
        graphics.renderOutline(getX() + 2, getY() + 2, getWidth() - 4, getHeight() - 4, 0xFF000000);

        drawPixelIcon(graphics, value, getX() + getWidth() / 2 - 7, getY() + getHeight() / 2 - 7);

        if (hovered && now - hoverStartedAt >= VALUE_HINT_DELAY_MS) {
            renderValueHint(graphics, value, now - hoverStartedAt - VALUE_HINT_DELAY_MS, mouseX, mouseY);
        }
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

    private void renderValueHint(GuiGraphics graphics, boolean value, long elapsed, int mouseX, int mouseY) {
        float progress = Math.min(1.0F, elapsed / (float) VALUE_HINT_ANIMATION_MS);
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);

        int hintWidth = 64;
        int hintHeight = 18;
        int x = mouseX + 12;
        int y = mouseY + 14 - Math.round((1.0F - eased) * 7.0F);
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        if (x + hintWidth > screenWidth - 2) x = mouseX - hintWidth - 8;
        if (y + hintHeight > screenHeight - 2) y = mouseY - hintHeight - 8;
        x = Math.max(2, Math.min(x, screenWidth - hintWidth - 2));
        y = Math.max(2, Math.min(y, screenHeight - hintHeight - 2));

        int alpha = Math.round(230 * eased);
        int background = (alpha << 24) | 0x00101010;
        int border = (Math.round(255 * eased) << 24) | 0x00000000;
        graphics.fill(x, y, x + hintWidth, y + hintHeight, background);
        graphics.renderOutline(x, y, hintWidth, hintHeight, border);
        int textColor = (Math.round(255 * eased) << 24) | (value ? 0x0000FF66 : 0x00FF5555);
        graphics.drawCenteredString(Minecraft.getInstance().font,
                value ? "True" : "False", x + hintWidth / 2, y + 5, textColor);
    }

    @Override
    public void renderString(GuiGraphics graphics, net.minecraft.client.gui.Font font, int color) {
        // The switch draws its own pixel-art state icon after rendering its background.
    }
}
