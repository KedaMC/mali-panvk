package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.multiplayer.ClientPacketListener")
public class ClientPacketListenerDiagMixin {
    private static int diag$ticks;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void loopfix$diagTick(CallbackInfo ci) {
        diag$ticks++;
        if (diag$ticks == 1 || diag$ticks % 20 == 0) {
            Object tracker = Diag.field(this, "levelLoadTracker");
            Diag.log("cplTick=" + diag$ticks + " " + Diag.describeTracker(tracker));
        }
    }
}
