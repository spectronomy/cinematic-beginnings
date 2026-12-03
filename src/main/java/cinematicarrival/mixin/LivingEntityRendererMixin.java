package cinematicarrival.mixin;

// Only up to 1.21.1: later versions have no Figura, and the hero is always drawn from the skin.
//? if <1.21.11 {
import cinematicarrival.client.ClientEvents;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hero's stand-in (for Figura) is nobody in the world: no name over its head. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$name(LivingEntity e, CallbackInfoReturnable<Boolean> cir) { if (ClientEvents.hideName(e)) cir.setReturnValue(false); }
}
//?}
