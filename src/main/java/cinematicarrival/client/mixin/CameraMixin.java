package cinematicarrival.client.mixin;

import cinematicarrival.client.FilmManager;
import cinematicarrival.client.scene.Film;
import cinematicarrival.client.scene.Shot;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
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
    @Shadow protected abstract void setRotation(float yRot, float xRot, float roll);

    @Inject(method = "setup", at = @At("TAIL"))
    private void cinematic_beginning$film(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        Film f = FilmManager.film;
        if (f == null) {
            if (FilmManager.spinning()) setRotation(FilmManager.spinYaw(), 0, 0); // behind the black screen
            return;
        }
        Shot.Cam c = f.camera(f.time(partialTick));
        setPosition(f.env.world(c.pos()));
        setRotation(c.yaw(), c.pitch(), c.roll());
    }
}
