package cinematicarrival.mixin;

import cinematicarrival.client.FilmManager;
import cinematicarrival.client.scene.Film;
import cinematicarrival.client.scene.Shot;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While a film plays, the camera is wherever the film puts it. Applied after vanilla has placed it at the player's eyes. */
@Mixin(value = Camera.class, priority = 1500) // applied after camera mods (third person, roll...): the film has the last word
abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 pos);
    //? if neoforge {
    @Shadow protected abstract void setRotation(float yRot, float xRot, float roll);
    //?} else {
    /*@Shadow protected abstract void setRotation(float yRot, float xRot);
    *///?}
    //? if !neoforge && >=1.21 {
    /*@Shadow @org.spongepowered.asm.mixin.Final private org.joml.Quaternionf rotation;
    @Shadow @org.spongepowered.asm.mixin.Final private org.joml.Vector3f forwards, up, left;
    //? if >=26.2 {
    /^@Shadow @org.spongepowered.asm.mixin.Final private static org.joml.Vector3fc FORWARDS, UP, LEFT;
    ^///?} else
    @Shadow @org.spongepowered.asm.mixin.Final private static org.joml.Vector3f FORWARDS, UP, LEFT;
    *///?}

    //? if >=26.1 {
    /*// the field of view is the camera's own now (GameRendererMixin on older versions)
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void cinematic_beginning$fov(float partialTick, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue((float) cinematicarrival.client.ClientEvents.fov(cir.getReturnValue(), partialTick, true));
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void cinematic_beginning$film(float partialTick, CallbackInfo ci) {
    *///?} elif >=1.21.11 {
    /*@Inject(method = "setup", at = @At("TAIL"))
    private void cinematic_beginning$film(net.minecraft.world.level.Level level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "setup", at = @At("TAIL"))
    private void cinematic_beginning$film(net.minecraft.world.level.BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
    //?}
        Film f = FilmManager.film;
        if (f == null) {
            if (FilmManager.spinning()) { // behind the black screen
                //? if neoforge {
                setRotation(FilmManager.spinYaw(), 0, 0);
                //?} else
                /*setRotation(FilmManager.spinYaw(), 0);*/
            }
            return;
        }
        Shot.Cam c = f.camera(f.time(partialTick));
        setPosition(f.env.world(c.pos()));
        //? if neoforge {
        setRotation(c.yaw(), c.pitch(), c.roll());
        //?} elif >=1.21 {
        /*setRotation(c.yaw(), c.pitch());
        // the roll, the way NeoForge's camera has it (vanilla has none): the view follows this rotation
        float d = (float) (Math.PI / 180);
        rotation.rotationYXZ((float) Math.PI - c.yaw() * d, -c.pitch() * d, -c.roll() * d);
        FORWARDS.rotate(rotation, forwards);
        UP.rotate(rotation, up);
        LEFT.rotate(rotation, left);
        *///?} else {
        /*setRotation(c.yaw(), c.pitch()); // the roll: GameRendererMixin
        *///?}
    }
}
