package cinematicarrival.mixin;

import cinematicarrival.client.FilmManager;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nothing moves the player while a film plays. */
//? if >=1.21.11 {
/*@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin extends net.minecraft.client.player.ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void cinematic_beginning$still(CallbackInfo ci) {
        if (!FilmManager.active()) return;
        keyPresses = net.minecraft.world.entity.player.Input.EMPTY;
        moveVector = net.minecraft.world.phys.Vec2.ZERO;
    }
}
*///?} else {
@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void cinematic_beginning$still(boolean sneaking, float sneakSpeed, CallbackInfo ci) {
        if (!FilmManager.active()) return;
        var in = (KeyboardInput) (Object) this;
        in.forwardImpulse = in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
    }
}
//?}
