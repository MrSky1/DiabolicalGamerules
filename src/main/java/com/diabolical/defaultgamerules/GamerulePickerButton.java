package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

/** Text-only gamerule picker entry with a hover highlight and no button background. */
final class GamerulePickerButton extends Button {
    GamerulePickerButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, Button.DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHoveredOrFocused();
        Component text = hovered
                ? getMessage().copy().withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD, ChatFormatting.UNDERLINE)
                : getMessage();
        MarqueeText.draw(graphics, Minecraft.getInstance().font, text,
                getX() + 4, getY() + (height - 8) / 2, width - 8,
                hovered ? 0xFF55FFFF : 0xFFE0E0E0, true);
    }
}
