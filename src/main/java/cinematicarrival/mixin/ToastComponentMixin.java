package cinematicarrival.mixin;

import cinematicarrival.client.FilmManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No toasts over the film. */
//? if >=1.21.11 {
/*@Mixin(net.minecraft.client.gui.components.toasts.ToastManager.class)
*///?} else
@Mixin(net.minecraft.client.gui.components.toasts.ToastComponent.class)
abstract class ToastComponentMixin {
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$toast(CallbackInfo ci) { if (FilmManager.active()) ci.cancel(); }
}
