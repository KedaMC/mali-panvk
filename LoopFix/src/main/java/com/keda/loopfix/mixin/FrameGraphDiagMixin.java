package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.blaze3d.framegraph.FrameGraphBuilder")
public class FrameGraphDiagMixin {
    @Inject(method = "execute(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder$Inspector;)V", at = @At("HEAD"))
    private void loopfix$diagExecHead(GraphicsResourceAllocator alloc, FrameGraphBuilder.Inspector inspector, CallbackInfo ci) {
        Diag.fgbHead++;
        Diag.logFrameGraph(Diag.fgbHead, this);
    }

    @Inject(method = "execute(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder$Inspector;)V", at = @At("TAIL"))
    private void loopfix$diagExecTail(GraphicsResourceAllocator alloc, FrameGraphBuilder.Inspector inspector, CallbackInfo ci) {
        Diag.fgbTail++;
    }
}
