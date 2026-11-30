package com.diabolical.defaultgamerules.mixin;

import com.diabolical.defaultgamerules.ModsButtonTracker;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.gui.widget.ModsButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Captures the Mods control at the moment a menu registers it. This preserves
 * widget identity even if another mod later changes its displayed text.
 */
@Mixin(Screen.class)
public abstract class ScreenWidgetTrackingMixin {
    @Inject(method = "addRenderableWidget", at = @At("TAIL"))
    private <T extends GuiEventListener & Renderable & NarratableEntry> void diabolicalDefaultGamerules$trackModsWidget(
            T widget,
            CallbackInfoReturnable<T> cir
    ) {
        Screen screen = (Screen) (Object) this;
        if (!(screen instanceof TitleScreen) && !(screen instanceof PauseScreen)) return;
        if (!(widget instanceof AbstractWidget abstractWidget)) return;

        if (isModsWidget(abstractWidget)) {
            ModsButtonTracker.register(abstractWidget);
        }
    }

    private static boolean isModsWidget(AbstractWidget widget) {
        if (widget instanceof ModsButton) return true;

        // Some menu mods replace NeoForge's class with their own named
        // ModsButton/ModListButton subclass.
        for (Class<?> type = widget.getClass(); type != null; type = type.getSuperclass()) {
            String simpleName = type.getSimpleName().toLowerCase(java.util.Locale.ROOT);
            if (simpleName.contains("modsbutton") || simpleName.contains("modlistbutton")) {
                return true;
            }
        }

        // A replacement may use a generic Button class but preserve the
        // semantic translation key. Inspect the component root, not rendered
        // text, so appended counts and localization do not affect detection.
        return widget.getMessage().getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("fml.menu.mods");
    }
}
