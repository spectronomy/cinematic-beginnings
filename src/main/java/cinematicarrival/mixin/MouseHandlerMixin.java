package cinematicarrival.mixin;

import cinematicarrival.client.FilmManager;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The mouse turns nothing while a film plays (what it moved meanwhile is dropped, not saved up). */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow private double accumulatedDX, accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$turn(CallbackInfo ci) {
        if (!FilmManager.active()) return;
        accumulatedDX = accumulatedDY = 0;
        ci.cancel();
    }
}
