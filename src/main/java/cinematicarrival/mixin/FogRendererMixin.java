package cinematicarrival.mixin;

import cinematicarrival.client.ClientEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The film's fog: the world appears from the hero outward, in the film's colour. */
//? if >=26.1 {
/*@Mixin(net.minecraft.client.renderer.fog.FogRenderer.class)
abstract class FogRendererMixin {
    // the fog as worked out for this frame, before it goes to the shaders (its colour is also the sky's clear colour)
    @org.spongepowered.asm.mixin.injection.Inject(method = "setupFog", at = @At("RETURN"))
    private void cinematic_beginning$fog(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.client.renderer.fog.FogData> cir) {
        var fog = cir.getReturnValue();
        float partialTick = ClientEvents.partialTick();
        float[] rgb = {fog.color.x, fog.color.y, fog.color.z};
        if (ClientEvents.fogColor(rgb, partialTick)) fog.color.set(rgb[0], rgb[1], rgb[2], fog.color.w);
        float reach = ClientEvents.fogReach(fog.renderDistanceEnd, partialTick);
        if (reach < fog.renderDistanceEnd) {
            fog.environmentalStart = Math.max(0, reach * 0.35f - 1);
            fog.environmentalEnd = reach;
            fog.skyEnd = Math.min(fog.skyEnd, reach);
            fog.cloudEnd = Math.min(fog.cloudEnd, reach);
        }
    }
}
*///?} elif >=1.21.11 {
/*@Mixin(net.minecraft.client.renderer.fog.FogRenderer.class)
abstract class FogRendererMixin {
    // the fog's colour and distances on their way to the shaders (the colour is also the sky's clear colour)
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "setupFog", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
    private void cinematic_beginning$fog(net.minecraft.client.renderer.fog.FogRenderer self, java.nio.ByteBuffer buffer, int at, org.joml.Vector4f colour,
                                         float start, float end, float distanceStart, float distanceEnd, float skyEnd, float cloudEnd,
                                         com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        float partialTick = ClientEvents.partialTick();
        float[] rgb = {colour.x, colour.y, colour.z};
        if (ClientEvents.fogColor(rgb, partialTick)) colour.set(rgb[0], rgb[1], rgb[2], colour.w);
        float reach = ClientEvents.fogReach(distanceEnd, partialTick);
        if (reach < distanceEnd) {
            start = Math.max(0, reach * 0.35f - 1);
            end = reach;
            skyEnd = Math.min(skyEnd, reach);
            cloudEnd = Math.min(cloudEnd, reach);
        }
        original.call(self, buffer, at, colour, start, end, distanceStart, distanceEnd, skyEnd, cloudEnd);
    }
}
*///?} else {
@Mixin(net.minecraft.client.renderer.FogRenderer.class)
abstract class FogRendererMixin {
    @org.spongepowered.asm.mixin.Shadow private static float fogRed, fogGreen, fogBlue;

    @org.spongepowered.asm.mixin.injection.Inject(method = "setupFog", at = @At("TAIL"))
    private static void cinematic_beginning$fog(net.minecraft.client.Camera camera, net.minecraft.client.renderer.FogRenderer.FogMode mode, float distance,
                                                boolean thick, float partialTick, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        float far = com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd(), reach = ClientEvents.fogReach(far, partialTick);
        if (reach == far) return;
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(Math.max(0, reach * 0.35f - 1));
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(reach);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "setupColor", at = @At("TAIL"))
    private static void cinematic_beginning$colour(net.minecraft.client.Camera camera, float partialTick, net.minecraft.client.multiplayer.ClientLevel level,
                                                   int distance, float darken, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        float[] rgb = {fogRed, fogGreen, fogBlue};
        if (!ClientEvents.fogColor(rgb, partialTick)) return;
        fogRed = rgb[0];
        fogGreen = rgb[1];
        fogBlue = rgb[2];
        com.mojang.blaze3d.systems.RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0);
    }
}
//?}
