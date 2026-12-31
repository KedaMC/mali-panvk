package com.keda.loopfix.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MC 26.x LoadingOverlay's fade-out can stall on Android (world loads and renders fine,
 * but the overlay never dismisses). Skip the 1-second fade once tick() has completed
 * onFinish() (fadeOutStart != -1) and progress has reached 100%.
 */
@Mixin(LoadingOverlay.class)
public class LoopFixMixin {
    @Shadow private float currentProgress;
    @Shadow private long fadeOutStart;
    @Shadow private Minecraft minecraft;

    @Inject(method = "fadeOutAnim()F", at = @At("HEAD"), cancellable = true)
    private void loopFix$instantFade(CallbackInfoReturnable<Float> cir) {
        if (this.fadeOutStart > -1L && this.currentProgress >= 1.0f)
            cir.setReturnValue(1.0f);
    }

    @Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
    private void loopFix$forceDismiss(DeltaTracker tracker, CallbackInfo ci) {
        if (this.fadeOutStart > -1L && this.currentProgress >= 1.0f
                && this.minecraft != null && this.minecraft.gui != null) {
            Gui gui = this.minecraft.gui;
            gui.setOverlay(null);
        }
    }
}
