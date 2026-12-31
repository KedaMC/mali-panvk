package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.LevelLoadingScreen")
public class LevelLoadingScreenDiagMixin {
    private static int diag$ticks;
    private long loopfix$stuckSince;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void loopfix$diagTick(CallbackInfo ci) {
        diag$ticks++;
        if (diag$ticks == 1 || diag$ticks % 20 == 0) {
            Object tracker = Diag.field(this, "loadTracker");
            Diag.log("loadingScreenTick=" + diag$ticks + " " + Diag.describeTracker(tracker));
        }
    }

    @Inject(method = "tick()V", at = @At("RETURN"))
    private void loopfix$diagTickEnd(CallbackInfo ci) {
        Object tracker = Diag.field(this, "loadTracker");
        if (tracker == null) return;
        if (Diag.call(tracker, "isLevelReady") == Boolean.TRUE) {
            loopfix$stuckSince = 0L;
            return;
        }
        Object state = Diag.field(tracker, "clientState");
        String stName = state == null ? "null" : state.getClass().getSimpleName();
        boolean waiting = "WaitingForServer".equals(stName)
                || "WaitingForPlayerChunk".equals(stName)
                || "ClientLevelReady".equals(stName);
        if (!waiting) {
            loopfix$stuckSince = 0L;
            return;
        }
        Object mc = Diag.field(this, "minecraft");
        if (mc == null || Diag.field(mc, "level") == null) {
            loopfix$stuckSince = 0L;
            return;
        }
        long now = System.currentTimeMillis();
        if (loopfix$stuckSince == 0L) {
            loopfix$stuckSince = now;
            return;
        }
        long elapsed = now - loopfix$stuckSince;
        if (elapsed < 5000L) return;
        String result = Diag.forceLoadingReady(tracker, this);
        Diag.log("FORCE_RECOVERY afterMs=" + elapsed + " " + result);
        loopfix$stuckSince = 0L;
    }

    @Inject(method = "onClose()V", at = @At("HEAD"))
    private void loopfix$diagClose(CallbackInfo ci) {
        Diag.log("loadingScreen.onClose() called at screenTick=" + diag$ticks);
        Object mc = Diag.field(this, "minecraft");
        if (mc != null && Diag.field(mc, "level") != null) {
            Diag.requestReconfigure(mc);
        }
    }
}
