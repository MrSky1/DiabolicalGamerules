package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class AnimatedEditorButton extends Button {
    private static final long BOUNCE_DURATION_MS = 160L;
    private static final long LETTER_STAGGER_MS = 160L;
    private static final float BOUNCE_HEIGHT = 4.0F;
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

        // Preserve the existing gentle grow/shrink effect and layer the new
        // sequential letter bounce on top of it.
        double phase = (System.currentTimeMillis() % 1400L) / 1400.0 * Math.PI * 2.0;
        float scale = (float) (0.9685 + 0.063 * (0.5 + 0.5 * Math.sin(phase)));
        graphics.pose().pushPose();
        graphics.pose().translate(getX() + getWidth() / 2.0, getY() + getHeight() / 2.0, 0);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(-(getX() + getWidth() / 2.0), -(getY() + getHeight() / 2.0), 0);
        renderBouncingLetters(graphics, font, color, System.currentTimeMillis() - hoverStartedAt);
        graphics.pose().popPose();
    }

    private void renderBouncingLetters(GuiGraphics graphics, Font font, int color, long elapsedSinceHover) {
        String text = getMessage().getString();
        int[] codePoints = text.codePoints().toArray();
        if (codePoints.length == 0) return;

        int totalWidth = font.width(text);
        int x = getX() + (getWidth() - totalWidth) / 2;
        int y = getY() + (getHeight() - 8) / 2;
        long cycle = codePoints.length * LETTER_STAGGER_MS + BOUNCE_DURATION_MS;

        for (int i = 0; i < codePoints.length; i++) {
            String letter = new String(Character.toChars(codePoints[i]));
            long elapsed = Math.floorMod(elapsedSinceHover - i * LETTER_STAGGER_MS, cycle);
            float lift = 0.0F;
            if (elapsed < BOUNCE_DURATION_MS) {
                double progress = elapsed / (double) BOUNCE_DURATION_MS;
                lift = (float) (Math.sin(progress * Math.PI) * BOUNCE_HEIGHT);
            }
            graphics.drawString(font, letter, x, y - Math.round(lift), color, true);
            x += font.width(letter);
        }
    }
}
