package cinematicarrival.client;

import cinematicarrival.CinematicArrival;
import cinematicarrival.client.render.ActorRenderer;
import cinematicarrival.client.render.Puppet;
import cinematicarrival.client.scene.Film;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** Game-bus hooks: the film takes over the camera, HUD, input and music while it plays, and gives them back after. */
@EventBusSubscriber(modid = CinematicArrival.ID, value = Dist.CLIENT)
public final class ClientEvents {
    @SubscribeEvent
    static void onTick(ClientTickEvent.Post e) { FilmManager.tick(); }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) { FilmManager.reset(); }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent e) {
        Film f = FilmManager.film;
        if (f == null || e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        float t = f.time(e.getPartialTick().getGameTimeDeltaPartialTick(false));
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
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

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onFov(ViewportEvent.ComputeFov e) {
        // the unseen turn before a film: a wide lens, so a few steps round cover every side (and the ground nearby)
        if (FilmManager.spinning() && e.usedConfiguredFov()) { e.setFOV(110); return; }
        Film f = FilmManager.film;
        if (f == null || !e.usedConfiguredFov() || f.lastCamera() == null) return;
        // the last shot lands on the player's own field of view (with its sprint/potion modifiers)
        float k = f.handoffProgress(f.time((float) e.getPartialTick()));
        e.setFOV(Mth.lerp(k * k, f.lastCamera().fov(), e.getFOV()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onFog(ViewportEvent.RenderFog e) {
        Film f = FilmManager.film;
        if (f == null) return;
        float v = f.voidness.at(f.time((float) e.getPartialTick()));
        if (v <= 0.001f) return;
        // the world appears from the actor outward: the fog wall starts at arm's length and runs to the horizon
        float far = e.getFarPlaneDistance();
        float reach = Mth.lerp((float) Math.pow(1 - v, 2.2), 1.5f, far);
        e.setNearPlaneDistance(Math.max(0, reach * 0.35f - 1));
        e.setFarPlaneDistance(reach);
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onFogColor(ViewportEvent.ComputeFogColor e) {
        Film f = FilmManager.film;
        if (f == null) return;
        float v = f.voidness.at(f.time((float) e.getPartialTick()));
        if (v <= 0.001f) return;
        int c = f.voidColor;
        float k = Math.min(1, v * 1.3f);
        e.setRed(Mth.lerp(k, e.getRed(), (c >> 16 & 255) / 255f));
        e.setGreen(Mth.lerp(k, e.getGreen(), (c >> 8 & 255) / 255f));
        e.setBlue(Mth.lerp(k, e.getBlue(), (c & 255) / 255f));
    }

    @SubscribeEvent
    static void onHand(RenderHandEvent e) { if (FilmManager.active()) e.setCanceled(true); }

    /** The real player stays invisible while the film plays, also with third-person view or first-person body mods. */
    @SubscribeEvent
    static void onRenderPlayer(RenderPlayerEvent.Pre e) {
        if (FilmManager.film != null && e.getEntity() == Minecraft.getInstance().player) e.setCanceled(true);
    }

    /** The actor's stand-in (for Figura) is nobody in the world: no name over its head. */
    @SubscribeEvent
    static void onNameTag(RenderNameTagEvent e) {
        if (Puppet.isDrawing(e.getEntity())) e.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
    }

    @SubscribeEvent
    static void onHighlight(RenderHighlightEvent.Block e) { if (FilmManager.active()) e.setCanceled(true); }

    // -------------------------------------------------------------- HUD

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onLayer(RenderGuiLayerEvent.Pre e) {
        float a = FilmManager.hudAlpha();
        if (a <= 0.001f) e.setCanceled(true);
        else if (a < 1) e.getGuiGraphics().setColor(1, 1, 1, a);
    }

    @SubscribeEvent
    static void onLayerPost(RenderGuiLayerEvent.Post e) {
        if (FilmManager.hudAlpha() < 1) e.getGuiGraphics().setColor(1, 1, 1, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onGui(RenderGuiEvent.Post e) {
        HudOverlay.render(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false));
    }

    @SubscribeEvent
    static void onToast(ToastAddEvent e) { if (FilmManager.active()) e.setCanceled(true); }

    @SubscribeEvent
    static void onMusic(SelectMusicEvent e) { if (FilmManager.active()) e.overrideMusic(null); }

    // -------------------------------------------------------------- input: nothing moves the player meanwhile

    @SubscribeEvent
    static void onMove(MovementInputUpdateEvent e) {
        if (!FilmManager.active()) return;
        var in = e.getInput();
        in.forwardImpulse = in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
    }

    @SubscribeEvent
    static void onTurn(CalculatePlayerTurnEvent e) {
        if (FilmManager.active()) e.setMouseSensitivity(-1 / 3.0); // vanilla maps this to zero turning
    }

    @SubscribeEvent
    static void onInteract(InputEvent.InteractionKeyMappingTriggered e) {
        if (FilmManager.active()) { e.setCanceled(true); e.setSwingHand(false); }
    }

    @SubscribeEvent
    static void onScreen(net.neoforged.neoforge.client.event.ScreenEvent.Opening e) {
        if (FilmManager.film != null && (e.getNewScreen() instanceof AbstractContainerScreen<?> || e.getNewScreen() instanceof ChatScreen))
            e.setCanceled(true);
    }

    private ClientEvents() {}
}
