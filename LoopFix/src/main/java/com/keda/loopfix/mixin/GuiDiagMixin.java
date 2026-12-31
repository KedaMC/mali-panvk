package com.keda.loopfix.mixin;

import com.keda.loopfix.Diag;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.Gui")
public class GuiDiagMixin {
    private static int diag$screenCalls;
    private static int diag$overlayCalls;

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void loopfix$diagScreen(Screen screen, CallbackInfo ci) {
        diag$screenCalls++;
        if (diag$screenCalls <= 20) {
            Diag.log("Gui.setScreen#" + diag$screenCalls + " -> " + Diag.cls(screen));
        }
    }

    @Inject(method = "setOverlay(Lnet/minecraft/client/gui/screens/Overlay;)V", at = @At("HEAD"))
    private void loopfix$diagOverlay(Overlay overlay, CallbackInfo ci) {
        diag$overlayCalls++;
        if (diag$overlayCalls <= 20) {
            Diag.log("Gui.setOverlay#" + diag$overlayCalls + " -> " + Diag.cls(overlay));
        }
    }
}
