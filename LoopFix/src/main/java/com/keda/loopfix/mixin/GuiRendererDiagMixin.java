package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.render.GuiRenderer")
public class GuiRendererDiagMixin {
    @Inject(method = "render()V", at = @At("HEAD"))
    private void loopfix$diagGuiRenderHead(CallbackInfo ci) {
        Diag.guiRenderHead++;
        if (Diag.guiRenderHead <= 3 || Diag.guiRenderHead % 120 == 0) {
            Object draws = Diag.field(this, "draws");
            Diag.log("GuiRenderer.render HEAD #" + Diag.guiRenderHead
                    + " draws=" + (draws instanceof java.util.List ? ((java.util.List<?>) draws).size() : "?"));
        }
    }

    @Inject(method = "render()V", at = @At("TAIL"))
    private void loopfix$diagGuiRenderTail(CallbackInfo ci) {
        Diag.guiRenderTail++;
    }

    @Inject(method = "draw()V", at = @At("HEAD"))
    private void loopfix$diagGuiDrawHead(CallbackInfo ci) {
        Diag.guiDrawHead++;
        Object draws = Diag.field(this, "draws");
        int size = draws instanceof java.util.List ? ((java.util.List<?>) draws).size() : -1;
        if (Diag.guiDrawHead <= 5 || (Diag.isAfterClose() && Diag.guiDrawHead % 120 == 0)) {
            Diag.log("GuiRenderer.draw HEAD #" + Diag.guiDrawHead + " draws=" + size);
        }
    }

    @Inject(method = "executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V", at = @At("HEAD"))
    private void loopfix$diagGuiRange(java.util.function.Supplier<String> label, RenderTarget rt, GpuBufferSlice uniforms, int start, int end, CallbackInfo ci) {
        Diag.guiExecRanges++;
        if (Diag.guiExecRanges <= 5 || (Diag.isAfterClose() && Diag.guiExecRanges % 120 == 0)) {
            Diag.log("GuiRenderer.executeDrawRange #" + Diag.guiExecRanges
                    + " [" + start + "," + end + ") target=" + Diag.cls(rt)
                    + "@" + Integer.toHexString(System.identityHashCode(rt)));
        }
    }
}
