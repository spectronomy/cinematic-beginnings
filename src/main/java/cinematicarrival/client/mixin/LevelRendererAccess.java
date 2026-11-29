package cinematicarrival.client.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The grid of terrain sections around the camera, to build all of it before a film (FilmManager). */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccess {
    @Accessor("viewArea")
    ViewArea cinematic_beginning$viewArea();
}
