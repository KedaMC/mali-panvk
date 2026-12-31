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
    private static String diag$lastScreen = "<none>";
    private static String diag$lastOverlay = "<none>";

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void loopfix$diagScreen(Screen screen, CallbackInfo ci) {
        diag$screenCalls++;
        String cls = Diag.cls(screen);
        boolean changed = !cls.equals(diag$lastScreen);
        diag$lastScreen = cls;
        if (changed || diag$screenCalls <= 40) {
            Diag.log("Gui.setScreen#" + diag$screenCalls + " -> " + cls + (changed ? " (changed)" : ""));
        }
    }

    @Inject(method = "setOverlay(Lnet/minecraft/client/gui/screens/Overlay;)V", at = @At("HEAD"))
    private void loopfix$diagOverlay(Overlay overlay, CallbackInfo ci) {
        diag$overlayCalls++;
        String cls = Diag.cls(overlay);
        boolean changed = !cls.equals(diag$lastOverlay);
        diag$lastOverlay = cls;
        if (changed || diag$overlayCalls <= 40) {
            Diag.log("Gui.setOverlay#" + diag$overlayCalls + " -> " + cls + (changed ? " (changed)" : ""));
        }
    }
}
