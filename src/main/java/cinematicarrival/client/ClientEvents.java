package cinematicarrival.client;

import cinematicarrival.client.render.ActorRenderer;
import cinematicarrival.client.render.Puppet;
import cinematicarrival.client.scene.Film;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The film takes over the camera, HUD, input and music while it plays, and gives them back after. Called from the
 * mixins in cinematicarrival.mixin (plain Minecraft, the same on every loader), and renderLevel from each loader's
 * world-render event (CinematicArrivalClient).
 */
public final class ClientEvents {
    /** This frame's partial tick (frozen while the game is paused). */
    public static float partialTick() {
        //? if >=1.21.11 {
        /*return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        *///?} elif >=1.21 {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        //?} else
        /*return Minecraft.getInstance().getFrameTime();*/
    }

    public static void tick() {
        FilmManager.tick();
        DevAutotest.tick();
    }

    /** In the world, right after its entities: the hero and the film's props. */
    //? if >=26.2 {
    /*public static void renderLevel(PoseStack ps, Vec3 cam, float partialTick, net.minecraft.client.renderer.SubmitNodeCollector nodes) {
        Film f = FilmManager.film;
        if (f == null) return;
        float t = f.time(partialTick);
        MultiBufferSource.BufferSource buffers = new MultiBufferSource.BufferSource(nodes);
    *///?} else {
    public static void renderLevel(PoseStack ps, Vec3 cam, float partialTick) {
        Film f = FilmManager.film;
        if (f == null) return;
        float t = f.time(partialTick);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
    //?}
        for (Film.Prop p : f.props) p.prepare(t);
        if (!f.hideActor) {
            boolean pov = f.pov.at(t) > 0.5f;
            // the camera flies into the actor's head at the end: fade them out as it gets close
            float near = pov ? 1 : (float) Mth.clamp((cam.distanceTo(f.actor.head(t)) - 0.35) / 0.7, 0, 1);
            // and dissolve them during the flight itself, so the lens never passes through the body
            near = Math.min(near, 1 - Mth.clamp((f.handoffProgress(t) - 0.1f) / 0.45f, 0, 1));
            float[] parts = ActorRenderer.partAlpha;
            if (pov) ActorRenderer.partAlpha = POV; // seen through their own eyes
            ActorRenderer.render(f.actor, t, ps, buffers, cam, near);
            ActorRenderer.partAlpha = parts;
        }
        for (Film.Prop p : f.props) p.render(ps, buffers, cam, t);
        buffers.endBatch();
    }

    private static final float[] POV = {0, 0, 1, 0}; // first person the vanilla way: only the arms (and what they hold)

    // -------------------------------------------------------------- camera, fog

    /** The field of view, after vanilla and every other mod have had their say. */
    public static double fov(double fov, float partialTick, boolean configured) {
        // the unseen turn before a film: a wide lens, so a few steps round cover every side (and the ground nearby)
        if (FilmManager.spinning() && configured) return 110;
        Film f = FilmManager.film;
        if (f == null || !configured || f.lastCamera() == null) return fov;
        // the last shot lands on the player's own field of view (with its sprint/potion modifiers)
        float k = f.handoffProgress(f.time(partialTick));
        return Mth.lerp(k * k, f.lastCamera().fov(), fov);
    }

    /**
     * Where the fog ends, after vanilla has set it to far: the world appears from the actor outward, from arm's length
     * to the horizon (FogRendererMixin starts the fog at 35% of this, less a block). far while the film leaves it alone.
     */
    public static float fogReach(float far, float partialTick) {
        Film f = FilmManager.film;
        if (f == null) return far;
        float v = f.voidness.at(f.time(partialTick));
        if (v <= 0.001f) return far;
        return Mth.lerp((float) Math.pow(1 - v, 2.2), 1.5f, far);
    }

    /** The fog (and sky) colour, rgb in place; false when the film leaves it alone. */
    public static boolean fogColor(float[] rgb, float partialTick) {
        Film f = FilmManager.film;
        if (f == null) return false;
        float v = f.voidness.at(f.time(partialTick));
        if (v <= 0.001f) return false;
        int c = f.voidColor;
        float k = Math.min(1, v * 1.3f);
        rgb[0] = Mth.lerp(k, rgb[0], (c >> 16 & 255) / 255f);
        rgb[1] = Mth.lerp(k, rgb[1], (c >> 8 & 255) / 255f);
        rgb[2] = Mth.lerp(k, rgb[2], (c & 255) / 255f);
        return true;
    }

    /** The real player stays invisible while the film plays, also with third-person view or first-person body mods. */
    public static boolean hidePlayer(Entity e) {
        return FilmManager.film != null && e == Minecraft.getInstance().player;
    }

    /** The actor's stand-in (for Figura) is nobody in the world: no name over its head. */
    public static boolean hideName(Entity e) { return Puppet.isDrawing(e); }

    // -------------------------------------------------------------- HUD

    /** Before the HUD: false to leave it out; it fades back in after a film. */
    public static boolean hudBefore(GuiGraphics g) {
        float a = FilmManager.hudAlpha();
        //? if >=1.21.11 {
        /*return a >= 0.5f; // the GUI has no tint for everything any more: it comes back halfway through its fade
        *///?} else {
        if (a <= 0.001f) return false;
        if (a < 1) g.setColor(1, 1, 1, a);
        return true;
        //?}
    }

    public static void hudAfter(GuiGraphics g) {
        //? if <1.21.11
        if (FilmManager.hudAlpha() < 1) g.setColor(1, 1, 1, 1);
    }

    /** Over the HUD (also when F1 hides it), under any screen: the cinema bars, lines, fades. */
    //? if >=1.21.11 {
    /*public static void overlay(GuiGraphics g, float partialTick) {
        if (Minecraft.getInstance().level != null) HudOverlay.render(g, partialTick);
    }
    *///?} else {
    public static void overlay(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        HudOverlay.render(g, partialTick);
        g.flush();
    }
    //?}

    /** Containers and chat stay shut while a film plays. */
    public static boolean refuse(Screen s) {
        return FilmManager.film != null && (s instanceof AbstractContainerScreen<?> || s instanceof ChatScreen);
    }

    private ClientEvents() {}
}
