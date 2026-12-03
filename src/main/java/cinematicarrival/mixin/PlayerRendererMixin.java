package cinematicarrival.mixin;

import cinematicarrival.client.ClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The real player stays invisible while the film plays, also with third-person view or first-person body mods. */
//? if >=1.21.11 {
/*// the player renderer works from a render state that no longer knows the player: the dispatcher leaves the player out
@Mixin(net.minecraft.client.renderer.entity.EntityRenderDispatcher.class)
abstract class PlayerRendererMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true) // (its arguments vary between versions)
    private void cinematic_beginning$hide(CallbackInfoReturnable<Boolean> cir,
                                          @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) net.minecraft.world.entity.Entity e) {
        if (ClientEvents.hidePlayer(e)) cir.setReturnValue(false);
    }
}
*///?} else {
@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$hide(net.minecraft.client.player.AbstractClientPlayer p, float yaw, float partialTick, com.mojang.blaze3d.vertex.PoseStack ps,
                                          net.minecraft.client.renderer.MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (ClientEvents.hidePlayer(p)) ci.cancel();
    }
}
//?}
