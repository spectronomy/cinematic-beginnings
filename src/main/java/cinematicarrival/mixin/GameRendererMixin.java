package cinematicarrival.mixin;

import cinematicarrival.client.ClientEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The film's field of view, its overlay over the HUD (drawn also when F1 hides the HUD), and on 1.20 its camera roll. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    //? if >=26.1 {
    /*// the field of view: CameraMixin
    *///?} elif >=1.21.11 {
    /*@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cinematic_beginning$fov(Camera camera, float partialTick, boolean configured, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue((float) ClientEvents.fov(cir.getReturnValue(), partialTick, configured));
    }
    *///?} else {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cinematic_beginning$fov(Camera camera, float partialTick, boolean configured, CallbackInfoReturnable<Double> cir) {
        cir.setReturnValue(ClientEvents.fov(cir.getReturnValue(), partialTick, configured));
    }
    //?}

    // right after the HUD, before any screen or loading overlay (GuiMixin from 26.2)
    //? if >=26.2 {
    /*// (GuiMixin)
    *///?} elif >=26.1 {
    /*@Inject(method = "extractGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0))
    *///?} else
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;", ordinal = 0))
    //? if >=1.21.11 && <26.2 {
    /*private void cinematic_beginning$overlay(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local net.minecraft.client.gui.GuiGraphics g) {
        ClientEvents.overlay(g, ClientEvents.partialTick()); // into the frame's GUI, which is drawn later as a whole
    }
    *///?} elif <26.2
    private void cinematic_beginning$overlay(CallbackInfo ci) { ClientEvents.overlay(ClientEvents.partialTick()); }

    //? if <1.21 {
    /*// vanilla 1.20 turns the view by pitch and yaw only; the film's roll comes first (where Forge puts its camera roll)
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V", shift = At.Shift.AFTER))
    private void cinematic_beginning$roll(float partialTick, long nanos, com.mojang.blaze3d.vertex.PoseStack ps, CallbackInfo ci) {
        cinematicarrival.client.scene.Film f = cinematicarrival.client.FilmManager.film;
        if (f != null) ps.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(f.camera(f.time(partialTick)).roll()));
    }
    *///?}
}
