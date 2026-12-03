package cinematicarrival.mixin;

import cinematicarrival.client.FilmManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No hands in front of the film's camera (also with shader packs, which draw the hands themselves). */
//? if >=26.3 {
/*@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
*///?} elif >=26.2 {
/*@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
*///?} else {
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
//?}
    private void cinematic_beginning$hands(CallbackInfo ci) { if (FilmManager.active()) ci.cancel(); }
}
