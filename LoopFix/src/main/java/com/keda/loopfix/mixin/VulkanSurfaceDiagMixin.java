package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.renderpearl.api.device.GpuSurface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface")
public class VulkanSurfaceDiagMixin {
    private static String loopfix$images(Object self) {
        Object imgs = Diag.field(self, "swapchainImages");
        return "images=" + (imgs == null ? "null" : Diag.call(imgs, "size"));
    }

    @Inject(method = "configure(Lcom/mojang/renderpearl/api/device/GpuSurface$Configuration;)V", at = @At("HEAD"))
    private void loopfix$vkConfigureHead(GpuSurface.Configuration cfg, CallbackInfo ci) {
        Diag.vkConfigures++;
        Diag.log("vk.configure#" + Diag.vkConfigures + " HEAD cfg=" + cfg);
    }

    @Inject(method = "configure(Lcom/mojang/renderpearl/api/device/GpuSurface$Configuration;)V", at = @At("RETURN"))
    private void loopfix$vkConfigureRet(GpuSurface.Configuration cfg, CallbackInfo ci) {
        Diag.log("vk.configure#" + Diag.vkConfigures + " RET "
                + loopfix$images(this)
                + " outOfDate=" + Diag.field(this, "swapchainOutOfDate")
                + " suboptimal=" + Diag.field(this, "swapchainSuboptimal")
                + " w=" + Diag.field(this, "swapchainWidth")
                + " h=" + Diag.field(this, "swapchainHeight"));
    }

    @Inject(method = "acquireNextTexture()V", at = @At("RETURN"))
    private void loopfix$vkAcquireRet(CallbackInfo ci) {
        Diag.vkAcquires++;
        if (Diag.takeDetailed()) {
            Diag.log("vk.acquireDetail frame#" + Diag.vkAcquires
                    + " imageIndex=" + Diag.field(this, "currentImageIndex")
                    + " acqSemIdx=" + Diag.field(this, "currentAcquireSemaphore")
                    + " " + loopfix$images(this)
                    + " outOfDate=" + Diag.field(this, "swapchainOutOfDate")
                    + " suboptimal=" + Diag.field(this, "swapchainSuboptimal"));
        } else if (Diag.vkAcquires <= 5 || Diag.vkAcquires % 200 == 0) {
            Diag.log("vk.acquire#" + Diag.vkAcquires
                    + " imageIndex=" + Diag.field(this, "currentImageIndex")
                    + " acqSemIdx=" + Diag.field(this, "currentAcquireSemaphore")
                    + " " + loopfix$images(this)
                    + " outOfDate=" + Diag.field(this, "swapchainOutOfDate")
                    + " suboptimal=" + Diag.field(this, "swapchainSuboptimal")
                    + " eaten=" + Diag.field(this, "eatenException"));
        }
    }

    @Inject(method = "present()V", at = @At("HEAD"))
    private void loopfix$vkPresentHead(CallbackInfo ci) {
        Diag.vkPresents++;
        if (Diag.vkPresents <= 5 || Diag.vkPresents % 200 == 0) {
            Diag.log("vk.present#" + Diag.vkPresents
                    + " imageIndex=" + Diag.field(this, "currentImageIndex")
                    + " " + loopfix$images(this)
                    + " outOfDate=" + Diag.field(this, "swapchainOutOfDate")
                    + " suboptimal=" + Diag.field(this, "swapchainSuboptimal"));
        }
    }

    @Inject(method = "present()V", at = @At("RETURN"))
    private void loopfix$vkPresentRet(CallbackInfo ci) {
        if (Diag.vkPresents <= 5 || Diag.vkPresents % 200 == 0) {
            Diag.log("vk.present RET#" + Diag.vkPresents
                    + " imageIndex=" + Diag.field(this, "currentImageIndex")
                    + " outOfDate=" + Diag.field(this, "swapchainOutOfDate")
                    + " suboptimal=" + Diag.field(this, "swapchainSuboptimal")
                    + " eaten=" + Diag.field(this, "eatenException"));
        }
    }

    @Inject(method = "throwIfFailure(ILjava/lang/String;)V", at = @At("HEAD"))
    private static void loopfix$vkThrowCheck(int result, String msg, CallbackInfo ci) {
        if (result != 0) {
            Diag.log("vk.throwIfFailure result=" + result + " msg=" + msg);
        }
    }
}
