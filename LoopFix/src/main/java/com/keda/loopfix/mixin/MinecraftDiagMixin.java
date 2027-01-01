package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.Minecraft")
public class MinecraftDiagMixin {
    private static int diag$ticks;
    private static int diag$renderFrames;
    private static int diag$lastRenderLog;

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void loopfix$diagTick(CallbackInfo ci) {
        Diag.pollTasks(this);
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
        Object surface = Diag.field(mc, "windowSurface");
        Diag.log("mcTick=" + diag$ticks
                + " pause=" + pause
                + " level=" + (level != null)
                + " player=" + (player != null)
                + " screen=" + Diag.cls(screen)
                + " overlay=" + Diag.cls(overlay)
                + " conn=" + (conn != null)
                + " needsReconfig=" + Diag.field(mc, "windowSurfaceNeedsReconfiguring")
                + " surfaceInvalid=" + Diag.field(mc, "surfaceIsInvalid")
                + " " + Diag.describeSurface(surface)
                + " " + Diag.describeTracker(tracker));
    }

    @Inject(method = "renderFrame(Z)V", at = @At("HEAD"))
    private void loopfix$diagRenderFrame(boolean bl, CallbackInfo ci) {
        diag$renderFrames++;
        if (diag$renderFrames - diag$lastRenderLog < 20) return;
        diag$lastRenderLog = diag$renderFrames;
        Object mc = this;
        Object gui = Diag.field(mc, "gui");
        Object screen = Diag.call(gui, "screen");
        Object overlay = Diag.call(gui, "overlay");
        Object level = Diag.field(mc, "level");
        Object surface = Diag.field(mc, "windowSurface");
        Object gameRenderer = Diag.field(mc, "gameRenderer");
        Object mainRT = Diag.call(gameRenderer, "mainRenderTarget");
        Diag.log("renderFrame=" + diag$renderFrames
                + " mcFps=" + Diag.field(mc, "fps")
                + " mcFrames=" + Diag.field(mc, "frames")
                + " level=" + (level != null)
                + " screen=" + Diag.cls(screen)
                + " overlay=" + Diag.cls(overlay)
                + " mainRT=" + Diag.cls(mainRT)
                + " rtW=" + Diag.field(mainRT, "width")
                + " rtH=" + Diag.field(mainRT, "height")
                + " needsReconfig=" + Diag.field(mc, "windowSurfaceNeedsReconfiguring")
                + " surfaceInvalid=" + Diag.field(mc, "surfaceIsInvalid")
                + " " + Diag.describeSurface(surface)
                + " acq=" + Diag.surfaceAcquires
                + " blit=" + Diag.surfaceBlits
                + " pres=" + Diag.surfacePresents
                + " cfg=" + Diag.surfaceConfigures
                + " vkAcq=" + Diag.vkAcquires
                + " vkPres=" + Diag.vkPresents
                + " vkCfg=" + Diag.vkConfigures);
        Diag.log("PIPE " + Diag.pipelineStats());
    }
}
