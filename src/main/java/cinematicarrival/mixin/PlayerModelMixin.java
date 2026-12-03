package cinematicarrival.mixin;

// Only up to 1.21.1: later versions have no Figura, and the hero is always drawn from the skin.
//? if <1.21.11 {
import cinematicarrival.client.render.ActorRenderer;
import cinematicarrival.client.render.Puppet;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The actor's stand-in takes the actor's pose; whatever reads the model after this (Figura) sees that pose. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void cinematic_beginning$pose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (Puppet.isDrawing(entity)) ActorRenderer.poseStandIn((PlayerModel<?>) (Object) this);
    }
}
//?}
