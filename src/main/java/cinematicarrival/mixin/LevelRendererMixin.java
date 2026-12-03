package cinematicarrival.mixin;

import cinematicarrival.client.FilmManager;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No block outline in the film. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    //? if >=26.2 {
    /*@Inject(method = "submitHitOutline", at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "renderHitOutline", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$outline(CallbackInfo ci) { if (FilmManager.active()) ci.cancel(); }
}
