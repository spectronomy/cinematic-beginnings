package cinematicarrival.mixin;

import cinematicarrival.client.ClientEvents;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The HUD: away while a film plays, fading back in after it. */
//? if >=26.2 {
/*@Mixin(Gui.class)
abstract class GuiMixin {
    // 26.2's Gui holds the HUD (Hud), the overlays and the screens: the HUD in or out, then the film's overlay over it
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "extractRenderState(Lnet/minecraft/client/DeltaTracker;ZZ)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private void cinematic_beginning$hud(net.minecraft.client.gui.Hud hud, GuiGraphics g, net.minecraft.client.DeltaTracker dt,
                                         com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        if (ClientEvents.hudBefore(g)) original.call(hud, g, dt);
        ClientEvents.overlay(g, ClientEvents.partialTick());
    }

    // containers and chat stay shut while a film plays (MinecraftMixin on older versions)
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$screen(net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) { if (ClientEvents.refuse(screen)) ci.cancel(); }
}
*///?} else {
//? if forge {
/*@Mixin(value = Gui.class, targets = "net.minecraftforge.client.gui.overlay.ForgeGui") // Forge's HUD replaces Gui.render
*///?} else
@Mixin(Gui.class)
abstract class GuiMixin {
    //? if >=26.1 {
    /*@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    *///?} else
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    //? if >=1.21 {
    private void cinematic_beginning$before(GuiGraphics g, net.minecraft.client.DeltaTracker partialTick, CallbackInfo ci) {
    //?} else
    /*private void cinematic_beginning$before(GuiGraphics g, float partialTick, CallbackInfo ci) {*/
        if (!ClientEvents.hudBefore(g)) ci.cancel();
    }

    //? if >=26.1 {
    /*@Inject(method = "extractRenderState", at = @At("TAIL"))
    *///?} else
    @Inject(method = "render", at = @At("TAIL"))
    //? if >=1.21 {
    private void cinematic_beginning$after(GuiGraphics g, net.minecraft.client.DeltaTracker partialTick, CallbackInfo ci) {
    //?} else
    /*private void cinematic_beginning$after(GuiGraphics g, float partialTick, CallbackInfo ci) {*/
        ClientEvents.hudAfter(g);
    }
}
//?}
