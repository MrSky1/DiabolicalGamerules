package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** Compact remove control with a red hover outline. */
final class GameruleRemoveButton extends Button {
    GameruleRemoveButton(int x, int y, int width, int height, OnPress onPress) {
        super(x, y, width, height, Component.literal("×"), onPress, Button.DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHoveredOrFocused();
        int background = hovered ? 0x55330000 : 0x33202020;
        int outline = hovered ? 0xFFFF3333 : 0xFF777777;
        graphics.fill(getX(), getY(), getX() + width, getY() + height, background);
        graphics.renderOutline(getX(), getY(), width, height, outline);
        graphics.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,
                getMessage().copy().withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                getX() + width / 2, getY() + (height - 8) / 2, 0xFFFF5555);
    }
}
