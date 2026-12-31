package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.frontend.FrontendGpuSurface")
public class SurfaceDiagMixin {
    @Inject(method = "configure(Lcom/mojang/renderpearl/api/device/GpuSurface$Configuration;)V", at = @At("HEAD"))
    private void loopfix$surfaceConfigure(GpuSurface.Configuration cfg, CallbackInfo ci) {
        Diag.surfaceConfigures++;
        Diag.log("surface.configure#" + Diag.surfaceConfigures + " -> " + cfg);
    }

    @Inject(method = "acquireNextTexture()V", at = @At("HEAD"))
    private void loopfix$surfaceAcquireHead(CallbackInfo ci) {
        Diag.surfaceAcquires++;
        if (Diag.surfaceAcquires <= 5 || Diag.surfaceAcquires % 200 == 0) {
            Diag.log("surface.acquire#" + Diag.surfaceAcquires + " " + Diag.describeSurface(this));
        }
    }

    @Inject(method = "acquireNextTexture()V", at = @At("RETURN"))
    private void loopfix$surfaceAcquireRet(CallbackInfo ci) {
        if (Diag.surfaceAcquires <= 5 || Diag.surfaceAcquires % 200 == 0) {
            Diag.log("surface.acquire RET#" + Diag.surfaceAcquires
                    + " hasImage=" + Diag.field(this, "hasImageAcquired")
                    + " hasBlit=" + Diag.field(this, "hasBlittedTexture"));
        }
    }

    @Inject(method = "blitFromTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V", at = @At("HEAD"))
    private void loopfix$surfaceBlit(CommandEncoder enc, GpuTextureView view, CallbackInfo ci) {
        Diag.surfaceBlits++;
        if (Diag.surfaceBlits <= 5 || Diag.surfaceBlits % 200 == 0) {
            Diag.log("surface.blit#" + Diag.surfaceBlits
                    + " hasImage=" + Diag.field(this, "hasImageAcquired")
                    + " hasBlit=" + Diag.field(this, "hasBlittedTexture")
                    + " enc=" + Diag.cls(enc)
                    + " view=" + Diag.cls(view));
        }
    }

    @Inject(method = "present()V", at = @At("HEAD"))
    private void loopfix$surfacePresentHead(CallbackInfo ci) {
        Diag.surfacePresents++;
        if (Diag.surfacePresents <= 5 || Diag.surfacePresents % 200 == 0) {
            Diag.log("surface.present#" + Diag.surfacePresents
                    + " hasImage=" + Diag.field(this, "hasImageAcquired")
                    + " hasBlit=" + Diag.field(this, "hasBlittedTexture"));
        }
    }

    @Inject(method = "present()V", at = @At("RETURN"))
    private void loopfix$surfacePresentRet(CallbackInfo ci) {
        if (Diag.surfacePresents <= 5 || Diag.surfacePresents % 200 == 0) {
            Diag.log("surface.present RET#" + Diag.surfacePresents
                    + " hasImage=" + Diag.field(this, "hasImageAcquired"));
        }
    }
}
