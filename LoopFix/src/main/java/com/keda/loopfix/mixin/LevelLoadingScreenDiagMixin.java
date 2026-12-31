package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.LevelLoadingScreen")
public class LevelLoadingScreenDiagMixin {
    private static int diag$ticks;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void loopfix$diagTick(CallbackInfo ci) {
        diag$ticks++;
        if (diag$ticks == 1 || diag$ticks % 20 == 0) {
            Object tracker = Diag.field(this, "loadTracker");
            Diag.log("loadingScreenTick=" + diag$ticks + " " + Diag.describeTracker(tracker));
        }
    }

    @Inject(method = "onClose()V", at = @At("HEAD"))
    private void loopfix$diagClose(CallbackInfo ci) {
        Diag.log("loadingScreen.onClose() called at screenTick=" + diag$ticks);
    }
}
