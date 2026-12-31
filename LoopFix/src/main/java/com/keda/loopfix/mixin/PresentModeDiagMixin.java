package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import com.mojang.renderpearl.api.device.GpuSurface;
import java.util.Collection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.mojang.renderpearl.api.device.GpuSurface$PresentMode")
public class PresentModeDiagMixin {
    @Inject(method = "getSupportedVsyncMode", at = @At("HEAD"), cancellable = true)
    private static void loopfix$forceFifo(Collection<?> modes, boolean vsync,
                                          CallbackInfoReturnable<GpuSurface.PresentMode> cir) {
        Diag.log("getSupportedVsyncMode vsync=" + vsync + " supported=" + modes + " -> FORCE FIFO");
        cir.setReturnValue(GpuSurface.PresentMode.FIFO);
    }
}
