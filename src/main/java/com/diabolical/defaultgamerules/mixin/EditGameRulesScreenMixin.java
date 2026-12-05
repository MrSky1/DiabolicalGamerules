package com.diabolical.defaultgamerules.mixin;

import com.diabolical.defaultgamerules.GameruleDefaults;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(EditGameRulesScreen.class)
public abstract class EditGameRulesScreenMixin {
    @Shadow @Final private GameRules gameRules;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void diabolicalDefaultGamerules$applyConfiguredValues(
            GameRules gameRules,
            Consumer<Optional<GameRules>> exitCallback,
            CallbackInfo ci
    ) {
        GameruleDefaults.applyConfiguredValues(this.gameRules);
    }
}
