package com.diabolical.defaultgamerules.mixin;

import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Allows the editor to control its panorama's actual rotation angle. */
@Mixin(PanoramaRenderer.class)
public interface PanoramaRendererAccessor {
    @Accessor("spin")
    void diabolicalGamerules$setSpin(float spin);
}
