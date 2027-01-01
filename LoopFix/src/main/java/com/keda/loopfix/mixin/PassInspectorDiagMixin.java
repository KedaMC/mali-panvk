package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.LevelRenderer$1")
public class PassInspectorDiagMixin {
    @Inject(method = "beforeExecutePass(Ljava/lang/String;)V", at = @At("HEAD"))
    private void loopfix$diagBeforePass(String name, CallbackInfo ci) {
        Diag.passEnter(name);
    }

    @Inject(method = "afterExecutePass(Ljava/lang/String;)V", at = @At("HEAD"))
    private void loopfix$diagAfterPass(String name, CallbackInfo ci) {
        Diag.passExit(name);
    }
}
