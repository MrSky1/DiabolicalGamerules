package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class AnimatedEditorButton extends Button {
    private static final long WAVE_PERIOD_MS = 900L;
    private static final double LETTER_PHASE_OFFSET = 0.38D;
    private static final float WAVE_HEIGHT = 1.95F;
    private boolean wasHovered;
    private long hoverStartedAt;

    public AnimatedEditorButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (isHovered() && GameruleDefaults.rainbowOnHover()) {
            graphics.renderOutline(getX(), getY(), getWidth(), getHeight(), rainbowColor());
        }
    }

    private int rainbowColor() {
        float hue = (System.currentTimeMillis() % 5500L) / 5500.0F;
        return java.awt.Color.HSBtoRGB(hue, 0.72F, 1.0F) | 0xFF000000;
    }

    @Override
    public void renderString(GuiGraphics graphics, Font font, int color) {
        boolean hovered = isHovered();
        if (hovered && !wasHovered) hoverStartedAt = System.currentTimeMillis();
        wasHovered = hovered;
        boolean animated = hovered && GameruleDefaults.editorButtonTextAnimated();
        if (hovered && GameruleDefaults.rainbowOnHover()) color = rainbowColor();

        if (!animated) {
            super.renderString(graphics, font, color);
            return;
        }

        // Keep the existing gentle grow/shrink effect alongside the new wave.
        double phase = (System.currentTimeMillis() % 2000L) / 2000.0 * Math.PI * 2.0;
        float scale = (float) (0.9685 + 0.063 * (0.5 + 0.5 * Math.sin(phase)));
        graphics.pose().pushPose();
        graphics.pose().translate(getX() + getWidth() / 2.0, getY() + getHeight() / 2.0, 0);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(-(getX() + getWidth() / 2.0), -(getY() + getHeight() / 2.0), 0);
        renderWaveLetters(graphics, font, color, System.currentTimeMillis() - hoverStartedAt);
        graphics.pose().popPose();
    }

    private void renderWaveLetters(GuiGraphics graphics, Font font, int color, long elapsedSinceHover) {
        String text = getMessage().getString();
        int[] codePoints = text.codePoints().toArray();
        if (codePoints.length == 0) return;

        int totalWidth = font.width(text);
        int x = getX() + (getWidth() - totalWidth) / 2;
        int y = getY() + (getHeight() - 8) / 2;
        double timePhase = (elapsedSinceHover % WAVE_PERIOD_MS) / (double) WAVE_PERIOD_MS * Math.PI * 2.0;

        for (int i = 0; i < codePoints.length; i++) {
            String letter = new String(Character.toChars(codePoints[i]));
            double letterPhase = timePhase - i * LETTER_PHASE_OFFSET;
            // Keep the vertical offset fractional instead of rounding to whole
            // pixels; the pose transform lets the glyph move smoothly between
            // GUI pixels rather than visibly stepping up and down.
            float lift = (float) (Math.sin(letterPhase) * WAVE_HEIGHT);
            graphics.pose().pushPose();
            graphics.pose().translate(0.0D, -lift, 0.0D);
            graphics.drawString(font, letter, x, y, color, true);
            graphics.pose().popPose();
            x += font.width(letter);
        }
    }
}
