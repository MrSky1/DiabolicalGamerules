package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class AnimatedEditorButton extends Button {
    public AnimatedEditorButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (isHovered() && GameruleDefaults.rainbowOnHover()) {
            int color = rainbowColor();
            graphics.renderOutline(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, color);
            graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), color);
        }
    }

    private int rainbowColor() {
        float hue = (System.currentTimeMillis() % 5000L) / 5000.0F;
        // Keep the rainbow vivid while lifting the colors away from their darker,
        // fully saturated primary shades.
        return java.awt.Color.HSBtoRGB(hue, 0.72F, 1.0F) | 0xFF000000;
    }

    @Override
    public void renderString(GuiGraphics graphics, Font font, int color) {
        if (isHovered() && GameruleDefaults.rainbowOnHover()) {
            color = rainbowColor();
        }
        if (isHovered() && GameruleDefaults.editorButtonTextGrowsAndShrinks()) {
            double phase = (System.currentTimeMillis() % 1400L) / 1400.0 * Math.PI * 2.0;
            float scale = (float) (0.97 + 0.06 * (0.5 + 0.5 * Math.sin(phase)));
            graphics.pose().pushPose();
            graphics.pose().translate(getX() + getWidth() / 2.0, getY() + getHeight() / 2.0, 0);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.pose().translate(-(getX() + getWidth() / 2.0), -(getY() + getHeight() / 2.0), 0);
            super.renderString(graphics, font, color);
            graphics.pose().popPose();
        } else {
            super.renderString(graphics, font, color);
        }
    }
}
