package cinematicarrival.mixin;

import cinematicarrival.client.ClientEvents;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The film's fog: the world appears from the hero outward, in the film's colour. */
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @Shadow private static float fogRed, fogGreen, fogBlue;

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void cinematic_beginning$fog(Camera camera, FogRenderer.FogMode mode, float distance, boolean thick, float partialTick, CallbackInfo ci) {
        ClientEvents.fog(partialTick);
    }

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void cinematic_beginning$colour(Camera camera, float partialTick, ClientLevel level, int distance, float darken, CallbackInfo ci) {
        float[] rgb = {fogRed, fogGreen, fogBlue};
        if (!ClientEvents.fogColor(rgb, partialTick)) return;
        fogRed = rgb[0];
        fogGreen = rgb[1];
        fogBlue = rgb[2];
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0);
    }
}
