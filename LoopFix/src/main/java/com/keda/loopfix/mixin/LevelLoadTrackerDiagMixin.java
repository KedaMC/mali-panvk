package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.multiplayer.LevelLoadTracker")
public class LevelLoadTrackerDiagMixin {
    @Inject(method = "loadingPacketsReceived()V", at = @At("HEAD"))
    private void loopfix$diagRecvBefore(CallbackInfo ci) {
        Object st = Diag.field(this, "clientState");
        Diag.log("tracker.loadingPacketsReceived() BEFORE state=" + Diag.cls(st)
                + " tracker@" + Integer.toHexString(System.identityHashCode(this)));
    }

    @Inject(method = "loadingPacketsReceived()V", at = @At("RETURN"))
    private void loopfix$diagRecvAfter(CallbackInfo ci) {
        Object st = Diag.field(this, "clientState");
        Diag.log("tracker.loadingPacketsReceived() AFTER state=" + Diag.cls(st));
    }

    @Inject(method = "startClientLoad(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;)V", at = @At("HEAD"))
    private void loopfix$diagStart(CallbackInfo ci) {
        Diag.log("tracker.startClientLoad() called tracker@"
                + Integer.toHexString(System.identityHashCode(this)));
    }
}
