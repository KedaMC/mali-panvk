package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface")
public class VulkanBlitSourceMixin {
    @ModifyVariable(
            method = "blitFromTexture(Lcom/mojang/renderpearl/backend/api/CommandEncoderBackend;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 2)
    private GpuTextureView loopfix$diagBlitSource(GpuTextureView view) {
        Object replacement = Diag.replaceBlitView(view);
        return replacement instanceof GpuTextureView ? (GpuTextureView) replacement : view;
    }
}
