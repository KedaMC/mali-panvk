package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.GameRenderer")
public class GameRendererDiagMixin {
    private static int diag$frames;
    private static int diag$lastLog;
    private static int diag$logged;

    @Inject(method = "render()V", at = @At("HEAD"))
    private void loopfix$diagRenderHead(CallbackInfo ci) {
        Diag.grRenderHead++;
        diag$frames++;
        if (!Diag.isAfterClose()) return;
        if (diag$frames - diag$lastLog < 20 || diag$logged >= 12) return;
        diag$lastLog = diag$frames;
        diag$logged++;
        Object state = Diag.field(this, "gameRenderState");
        Object shouldRenderLevel = state == null ? null : Diag.field(state, "shouldRenderLevel");
        Object applied = Diag.field(this, "appliedPostEffects");
        Object failed = Diag.field(this, "failedPostEffects");
        Object requested = state == null ? null : Diag.field(state, "requestedPostEffects");
        Object screen = null;
        Object mc = Diag.field(this, "minecraft");
        if (mc != null) {
            Object gui = Diag.field(mc, "gui");
            screen = Diag.call(gui, "screen");
        }
        Diag.log("gr.render framesSinceClose=" + diag$frames
                + " shouldRenderLevel=" + shouldRenderLevel
                + " requested=" + requested
                + " applied=" + applied
                + " failed=" + failed
                + " screen=" + Diag.cls(screen));
        Diag.log("PIPE " + Diag.pipelineStats());
    }

    @Inject(method = "render()V", at = @At("TAIL"))
    private void loopfix$diagRenderTail(CallbackInfo ci) {
        Diag.grRenderTail++;
        if (Diag.isAfterClose()) {
            Diag.applyClear(this);
        }
    }

    @Inject(method = "renderLevel()V", at = @At("HEAD"))
    private void loopfix$diagLevelHead(CallbackInfo ci) {
        Diag.grLevelHead++;
        if (Diag.grLevelHead == 1) Diag.log("gr.renderLevel HEAD");
    }

    @Inject(method = "renderLevel()V", at = @At("TAIL"))
    private void loopfix$diagLevelTail(CallbackInfo ci) {
        Diag.grLevelTail++;
    }
}
