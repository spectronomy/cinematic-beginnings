package cinematicarrival.client.render;

//? if >=1.21.11 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
//? if >=26.1 {
/^import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
^///?} else
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;

/^*
 * The GUI's 3D scenes on 1.21.11 and later (the book scene's library, the settings' rift): the GUI no longer draws
 * 3D in place, it draws such a scene into a texture of its own (with its own depth) and lays that on the screen.
 * Registered by each loader (CinematicArrivalClient).
 ^/
public final class Gui3D extends PictureInPictureRenderer<Gui3D.State> {
    /^* Draws the scene: the pose stack is the GUI's (the area's top left corner, one unit a GUI pixel, y down, z toward the viewer). ^/
    public interface Scene { void draw(PoseStack ps, MultiBufferSource.BufferSource buffers); }

    public record State(Scene scene, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {
        @Override public float scale() { return 1; }
    }

    /^* Puts the scene over (x0, y0)-(x1, y1) of the screen, in the GUI's drawing order, within its current clipping. ^/
    public static void draw(GuiGraphics g, int x0, int y0, int x1, int y1, Scene scene) {
        // the clipping rectangle, found along the middle lines (its stack is private outside Fabric)
        int cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, top = y0, bottom = y1, left = x0, right = x1;
        if (!g.containsPointInScissor(cx, cy)) return; // scrolled out of sight
        while (!g.containsPointInScissor(cx, top)) top++;
        while (!g.containsPointInScissor(cx, bottom - 1)) bottom--;
        while (!g.containsPointInScissor(left, cy)) left++;
        while (!g.containsPointInScissor(right - 1, cy)) right--;
        ScreenRectangle area = new ScreenRectangle(left, top, right - left, bottom - top);
        boolean whole = left == x0 && top == y0 && right == x1 && bottom == y1;
        State state = new State(scene, x0, y0, x1, y1, whole ? null : area, area);
        //? if >=26.1 {
        /^((cinematicarrival.mixin.GuiStateAccess) g).cinematic_beginning$state().addPicturesInPictureState(state);
        ^///?} else
        ((cinematicarrival.mixin.GuiStateAccess) g).cinematic_beginning$state().submitPicturesInPictureState(state);
    }

    @Override public Class<State> getRenderStateClass() { return State.class; }

    @Override protected String getTextureLabel() { return "cinematic_beginning scene"; }

    //? if >=26.2 {
    /^private Gui3D() {}

    // 26.2's picture renderers have no buffers of their own: the scene is drawn right away, into this texture
    public static Gui3D create(MultiBufferSource.BufferSource unused) { return new Gui3D(); }

    @Override
    protected void renderToTexture(State state, PoseStack given, net.minecraft.client.renderer.SubmitNodeCollector nodes) {
        var buffers = new MultiBufferSource.BufferSource(nodes);
        draw(state, buffers);
        buffers.endBatch();
    }
    ^///?} else {
    private Gui3D(MultiBufferSource.BufferSource buffers) { super(buffers); }

    public static Gui3D create(MultiBufferSource.BufferSource buffers) { return new Gui3D(buffers); }

    @Override
    protected void renderToTexture(State state, PoseStack given) { draw(state, bufferSource); }
    //?}

    private static void draw(State state, MultiBufferSource.BufferSource buffers) {
        PoseStack ps = new PoseStack(); // the texture's pixels from its top left, y down: the GUI's own frame, scaled
        float k = Minecraft.getInstance().getWindow().getGuiScale();
        ps.scale(k, k, k); // uniform: the normals stay as they are, and the lighting with them
        state.scene().draw(ps, buffers);
    }
}
*///?}
