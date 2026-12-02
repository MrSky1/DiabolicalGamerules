package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Mod navigation button with a crisp label and instant hover emphasis. */
final class ModJumpButton extends Button {
    ModJumpButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, Button.DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHoveredOrFocused();
        int textColor = hovered ? GameruleDefaults.editorModHeadersColor() : 0xFFE0E0E0;
        float scale = hovered ? 1.10F : 1.0F;
        int scaledWidth = Math.round(width * scale);
        int scaledHeight = Math.round(height * scale);
        int left = getX() + (width - scaledWidth) / 2;
        int top = getY() + (height - scaledHeight) / 2;
        int right = left + scaledWidth;
        int bottom = top + scaledHeight;

        // 40% transparent black button fill; draw each border edge explicitly
        // so the hover outline remains exactly one pixel and uniform.
        graphics.fill(left, top, right, bottom, 0x99212121);
        int outline = hovered ? textColor : 0xFF101010;
        graphics.fill(left, top, right, top + 1, outline);
        graphics.fill(left, bottom - 1, right, bottom, outline);
        graphics.fill(left, top + 1, left + 1, bottom - 1, outline);
        graphics.fill(right - 1, top + 1, right, bottom - 1, outline);

        // Keep the glyphs at native scale for crisp, readable text.
        graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                getX() + width / 2, getY() + (height - 8) / 2, textColor);
    }
}
