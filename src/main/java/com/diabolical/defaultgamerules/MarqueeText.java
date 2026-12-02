package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Draws long labels in a clipped viewport, smoothly moving back and forth. */
final class MarqueeText {
    private static final long CYCLE_NANOS = 5_000_000_000L;

    private MarqueeText() {}

    static void draw(GuiGraphics graphics, Font font, Component text, int x, int y,
                     int maxWidth, int color, boolean centered) {
        if (maxWidth <= 0) return;
        int textWidth = font.width(text);
        graphics.enableScissor(x, y - 1, x + maxWidth, y + font.lineHeight + 1);
        if (textWidth <= maxWidth) {
            int drawX = centered ? x + (maxWidth - textWidth) / 2 : x;
            graphics.drawString(font, text, drawX, y, color, false);
        } else {
            long phase = Math.floorMod(System.nanoTime() + (long) text.getString().hashCode() * 1_000_000L,
                    CYCLE_NANOS);
            double progress = phase / (double) CYCLE_NANOS;
            double pingPong = progress < 0.5 ? progress * 2.0 : (1.0 - progress) * 2.0;
            int offset = (int) Math.round((textWidth - maxWidth) * pingPong);
            graphics.drawString(font, text, x - offset, y, color, false);
        }
        graphics.disableScissor();
    }
}
