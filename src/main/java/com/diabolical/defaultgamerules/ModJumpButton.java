package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Compact mod-jump button with an instant color and size emphasis on hover. */
final class ModJumpButton extends Button {
    ModJumpButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, Button.DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHoveredOrFocused();
        int color = hovered ? GameruleDefaults.editorModHeadersColor() : 0xFFE0E0E0;
        float scale = hovered ? 1.08F : 1.0F;
        float centerX = getX() + width / 2.0F;
        float centerY = getY() + height / 2.0F;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, centerY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        int left = -width / 2, top = -height / 2;
        graphics.fill(left, top, left + width, top + height, 0xFF212121);
        graphics.renderOutline(left, top, width, height,
                hovered ? color : 0xFF101010);
        graphics.drawCenteredString(Minecraft.getInstance().font, getMessage(),
                0, -4, color);
        graphics.pose().popPose();
    }
}
