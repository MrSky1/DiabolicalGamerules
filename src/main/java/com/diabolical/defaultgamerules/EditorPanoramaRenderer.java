package com.diabolical.defaultgamerules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.resources.ResourceLocation;
import com.diabolical.defaultgamerules.mixin.PanoramaRendererAccessor;

/**
 * Shared custom panorama state for the editor and Add Gamerules screens.
 * Keeping one renderer and one rotation clock makes transitions between the
 * screens seamless and applies Minecraft's panorama speed setting identically.
 */
public final class EditorPanoramaRenderer {
    private static final String CUSTOM_PANORAMA_PATH = "textures/gui/title/background/panorama/panorama";
    private static final long INTRO_DURATION_NANOS = 1_200_000_000L;
    private static final float INTRO_START_MULTIPLIER = 12.0F;

    private static PanoramaRenderer renderer;
    private static boolean initialized;
    private static boolean introPlayedThisSession;
    private static long introStartNanos = -1L;
    private static long lastRenderNanos = -1L;
    private static float spinDegrees;

    private EditorPanoramaRenderer() {}

    /** Starts the one-time opening animation when the main editor first opens. */
    public static void beginMainEditorSession() {
        if (!introPlayedThisSession) {
            introPlayedThisSession = true;
            introStartNanos = System.nanoTime();
        }
    }

    private static void initialize(Minecraft minecraft) {
        initialized = true;
        for (int face = 0; face < 6; face++) {
            ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(
                    DiabolicalDefaultGamerules.MOD_ID, CUSTOM_PANORAMA_PATH + "_" + face + ".png");
            if (minecraft.getResourceManager().getResource(texture).isEmpty()) return;
        }

        renderer = new PanoramaRenderer(new CubeMap(ResourceLocation.fromNamespaceAndPath(
                DiabolicalDefaultGamerules.MOD_ID, CUSTOM_PANORAMA_PATH)));
    }

    private static double panoramaScrollSpeed(Minecraft minecraft) {
        if (minecraft == null || minecraft.options == null) return 1.0D;
        try {
            return minecraft.options.panoramaSpeed().get();
        } catch (RuntimeException ignored) {
            return 1.0D;
        }
    }

    private static float introSpeedMultiplier(long now) {
        if (introStartNanos < 0L) return 1.0F;

        double progress = (double) (now - introStartNanos) / INTRO_DURATION_NANOS;
        if (progress >= 1.0D) {
            introStartNanos = -1L;
            return 1.0F;
        }

        double remaining = 1.0D - Math.max(0.0D, progress);
        return (float) (1.0D + (INTRO_START_MULTIPLIER - 1.0D) * remaining * remaining);
    }

    /**
     * Renders the shared custom panorama. Returns false when the six custom
     * panorama textures are incomplete so the calling screen can use Minecraft's
     * normal background fallback.
     */
    public static boolean render(GuiGraphics graphics, int width, int height, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!initialized) initialize(minecraft);
        if (renderer == null) return false;

        long now = System.nanoTime();
        if (lastRenderNanos < 0L) lastRenderNanos = now;
        double elapsedSeconds = Math.max(0.0D, (now - lastRenderNanos) / 1_000_000_000.0D);
        lastRenderNanos = now;

        spinDegrees = (spinDegrees + (float) (elapsedSeconds * 2.0D
                * panoramaScrollSpeed(minecraft) * introSpeedMultiplier(now))) % 360.0F;
        ((PanoramaRendererAccessor) renderer).diabolicalGamerules$setSpin(spinDegrees);
        renderer.render(graphics, width, height, 1.0F, partialTick);
        return true;
    }
}
