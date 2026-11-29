package cinematicarrival.client.mixin;

import cinematicarrival.client.FilmManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Figura (optional; without it this does nothing): while a film plays the player is seen from outside, so avatar
 * scripts asking renderer:isFirstPerson() hear no. Avatars commonly hide their head in first person (SquAPI's smooth
 * head hides head and torso), and the hero would walk the whole film headless.
 */
@Pseudo
@Mixin(targets = "org.figuramc.figura.lua.api.RendererAPI", remap = false)
abstract class FiguraRendererMixin {
    @Inject(method = "isFirstPerson", at = @At("HEAD"), cancellable = true, require = 0)
    private void cinematic_beginning$seenFromOutside(CallbackInfoReturnable<Boolean> cir) {
        if (FilmManager.film != null) cir.setReturnValue(false);
    }
}
