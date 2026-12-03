package cinematicarrival.mixin;

import cinematicarrival.client.ClientEvents;
import cinematicarrival.client.FilmManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The film's tick; and while it plays no attacking, using or picking, and no container or chat screen. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void cinematic_beginning$tick(CallbackInfo ci) { ClientEvents.tick(); }

    //? if <26.2 {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$screen(Screen screen, CallbackInfo ci) { if (ClientEvents.refuse(screen)) ci.cancel(); }
    //?}

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$attack(CallbackInfoReturnable<Boolean> cir) { if (FilmManager.active()) cir.setReturnValue(false); }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$mine(boolean leftClick, CallbackInfo ci) { if (FilmManager.active()) ci.cancel(); }

    //? if >=26.1 {
    /*@Inject(method = {"startUseItem", "pickBlockOrEntity"}, at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = {"startUseItem", "pickBlock"}, at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$use(CallbackInfo ci) { if (FilmManager.active()) ci.cancel(); }
}
