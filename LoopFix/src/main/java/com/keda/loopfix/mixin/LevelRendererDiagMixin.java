package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.LevelRenderer")
public class LevelRendererDiagMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V", at = @At("HEAD"))
    private void loopfix$diagLrHead(GraphicsResourceAllocator alloc, boolean bl, CameraRenderState cam,
                                    GpuBufferSlice fog, boolean bl2, CallbackInfo ci) {
        Diag.beginLevelFrame();
        if (Diag.lrHead <= 3) {
            Diag.log("LevelRenderer.render HEAD #" + Diag.lrHead
                    + " multiDrawIndirect=" + Diag.field(this, "usingMultiDrawIndirectForTerrain")
                    + " multiDrawAvailable=" + Diag.field(this, "multiDrawIndirectAvailable"));
        }
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V", at = @At("TAIL"))
    private void loopfix$diagLrTail(GraphicsResourceAllocator alloc, boolean bl, CameraRenderState cam,
                                    GpuBufferSlice fog, boolean bl2, CallbackInfo ci) {
        Diag.endLevelFrame();
        if (Diag.lrTail <= 3) {
            Diag.log("LevelRenderer.render TAIL #" + Diag.lrTail + " passes=[" + Diag.pipelineStats() + "]");
        }
    }
}
