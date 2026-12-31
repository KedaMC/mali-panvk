package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.Minecraft")
public class MinecraftDiagMixin {
    private static int diag$ticks;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void loopfix$diagTick(CallbackInfo ci) {
        diag$ticks++;
        if (diag$ticks % 20 != 1) return;
        Object mc = this;
        Object gui = Diag.field(mc, "gui");
        Object screen = Diag.call(gui, "screen");
        Object overlay = Diag.call(gui, "overlay");
        Object level = Diag.field(mc, "level");
        Object pause = Diag.field(mc, "pause");
        Object player = Diag.field(mc, "player");
        Object conn = Diag.call(mc, "getConnection");
        Object tracker = conn == null ? null : Diag.field(conn, "levelLoadTracker");
        Diag.log("mcTick=" + diag$ticks
                + " pause=" + pause
                + " level=" + (level != null)
                + " player=" + (player != null)
                + " screen=" + Diag.cls(screen)
                + " overlay=" + Diag.cls(overlay)
                + " conn=" + (conn != null)
                + " " + Diag.describeTracker(tracker));
    }
}
