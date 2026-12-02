package com.diabolical.defaultgamerules;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Draws long labels in a clipped viewport, smoothly moving back and forth. */
final class MarqueeText {
    // Each direction takes 3.2 seconds, followed by a 2.2-second pause.
    private static final long TRAVEL_NANOS = 3_200_000_000L;
    private static final long REST_NANOS = 2_200_000_000L;
    private static final long CYCLE_NANOS = 2L * (TRAVEL_NANOS + REST_NANOS);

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
            long travelAndRest = TRAVEL_NANOS + REST_NANOS;
            long positionInHalf = phase % travelAndRest;
            boolean movingForward = phase < travelAndRest;
            double eased;
            if (positionInHalf >= TRAVEL_NANOS) {
                eased = 1.0; // Rest at the far end before reversing.
            } else {
                double t = positionInHalf / (double) TRAVEL_NANOS;
                eased = t * t * (3.0 - 2.0 * t); // Smooth acceleration and deceleration.
            }
            double progress = movingForward ? eased : 1.0 - eased;
            int offset = (int) Math.round((textWidth - maxWidth) * progress);
            graphics.drawString(font, text, x - offset, y, color, false);
        }
        graphics.disableScissor();
    }
}
