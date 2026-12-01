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
//? if forge {
/*@Mixin(value = Gui.class, targets = "net.minecraftforge.client.gui.overlay.ForgeGui") // Forge's HUD replaces Gui.render
*///?} else
@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    //? if >=1.21 {
    private void cinematic_beginning$before(GuiGraphics g, net.minecraft.client.DeltaTracker partialTick, CallbackInfo ci) {
    //?} else
    /*private void cinematic_beginning$before(GuiGraphics g, float partialTick, CallbackInfo ci) {*/
        if (!ClientEvents.hudBefore(g)) ci.cancel();
    }

    @Inject(method = "render", at = @At("TAIL"))
    //? if >=1.21 {
    private void cinematic_beginning$after(GuiGraphics g, net.minecraft.client.DeltaTracker partialTick, CallbackInfo ci) {
    //?} else
    /*private void cinematic_beginning$after(GuiGraphics g, float partialTick, CallbackInfo ci) {*/
        ClientEvents.hudAfter(g);
    }
}
