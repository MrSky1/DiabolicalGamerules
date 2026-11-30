package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public final class EditorToggleButton extends Button {
    private static final long VALUE_HINT_DELAY_MS = 4000L;
    private static final long VALUE_HINT_ANIMATION_MS = 220L;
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

        String icon = value ? "✓" : "✕";
        int iconColor = value ? 0xFF7CFF9A : 0xFFFF8585;
        graphics.drawCenteredString(Minecraft.getInstance().font, icon,
                getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, iconColor);

        if (hovered && now - hoverStartedAt >= VALUE_HINT_DELAY_MS) {
            renderValueHint(graphics, value, now - hoverStartedAt - VALUE_HINT_DELAY_MS);
        }
    }

    private void renderValueHint(GuiGraphics graphics, boolean value, long elapsed) {
        float progress = Math.min(1.0F, elapsed / (float) VALUE_HINT_ANIMATION_MS);
        // Ease out while sliding the small value label upward into place.
        float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
        int y = getY() - 21 + Math.round((1.0F - eased) * 7.0F);
        int hintWidth = 76;
        int x = getX() + (getWidth() - hintWidth) / 2;
        int alpha = Math.round(220 * eased);
        int background = (alpha << 24) | 0x00101010;
        int border = (Math.round(255 * eased) << 24);
        graphics.fill(x, y, x + hintWidth, y + 18, background);
        graphics.renderOutline(x, y, hintWidth, 18, border | 0x00000000);
        int textColor = (Math.round(255 * eased) << 24) | (value ? 0x0000FF66 : 0x00FF5555);
        graphics.drawCenteredString(Minecraft.getInstance().font,
                value ? "True" : "False", x + hintWidth / 2, y + 5, textColor);
    }

    @Override
    public void renderString(GuiGraphics graphics, net.minecraft.client.gui.Font font, int color) {
        // The switch draws its own state icon after rendering its background.
    }
}
