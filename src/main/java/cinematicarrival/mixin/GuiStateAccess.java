package cinematicarrival.mixin;

//? if >=1.21.11 {
/*import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/^* The frame's GUI state, where Gui3D puts its scenes (public on Fabric only). ^/
@Mixin(GuiGraphics.class)
public interface GuiStateAccess {
    //? if >=26.1 {
    /^@Accessor("guiRenderState") net.minecraft.client.renderer.state.gui.GuiRenderState cinematic_beginning$state();
    ^///?} else
    @Accessor("guiRenderState") net.minecraft.client.gui.render.state.GuiRenderState cinematic_beginning$state();
}
*///?}
