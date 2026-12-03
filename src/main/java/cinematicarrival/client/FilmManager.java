package cinematicarrival.client;

import cinematicarrival.Network;
import cinematicarrival.client.render.ActorRenderer;
import cinematicarrival.client.scene.Director;
import cinematicarrival.client.scene.Env;
import cinematicarrival.client.scene.Film;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Runs at most one film: waits for the world to be ready behind a black screen, has the director pick and build
 * a scene, plays it, lets the player skip, and hands control back cleanly.
 */
public final class FilmManager {
    public static Film film;
    /** Waiting to start: an arrival from the server (intro) or a preview asked for in-game. */
    private static boolean pending, pendingPreview;
    private static String pendingScene;
    private static long pendingSince;
    /** Real time of the last end, for the fade back to the HUD; and of a skip in progress. */
    private static long endedAt, skipAt, fadeFromBlackUntil;
    private static long holdStart;
    private static MusicTrack music;
    /** A terrain renderer that replaces vanilla's: the vanilla section grid is not what it draws. */
    private static final boolean OTHER_TERRAIN = cinematicarrival.Platform.isLoaded("sodium") || cinematicarrival.Platform.isLoaded("embeddium");

    /** The player's first arrival (scene: the one the server asks for, null for the player's own setting). */
    public static void playIntro(String scene) {
        if (!Config.ENABLED.get()) { release(); return; }
        begin(false, scene);
    }

    /** Play a scene right here (null: let the director choose). */
    public static void preview(String scene) {
        if (film != null) stop(false);
        begin(true, scene);
    }

    /** What the server's films say (its ServerConfig texts), for this connection. */
    private static cinematicarrival.Network.Texts serverTexts = cinematicarrival.Network.Texts.NONE;

    public static cinematicarrival.Network.Texts serverTexts() { return serverTexts; }

    /** From the server: the first-arrival intro, or an operator's /cinematic replay (played like a preview). */
    public static void fromServer(String scene, boolean replay, cinematicarrival.Network.Texts texts) {
        serverTexts = texts;
        String s = scene == null || scene.isEmpty() ? null : scene;
        if (replay) preview(s);
        else playIntro(s);
    }

    private static void begin(boolean isPreview, String scene) {
        pending = true;
        pendingPreview = isPreview;
        pendingScene = scene;
        pendingSince = Util.getMillis();
        spinning = false;
        sidesBuilt = 0;
        lastSide = -1;
    }

    // ---- while blind, with a terrain renderer that only builds what the camera faces (Sodium and the like): the
    // camera turns round, unseen, so every side gets built; a side counts once nothing is left to build facing it
    private static boolean spinning;
    private static float spin;
    private static int sidesBuilt, lastSide, quietTicks;

    /** The black-screen camera turn: true while it runs, and its current yaw (CameraMixin, ClientEvents). */
    public static boolean spinning() { return pending && spinning; }

    public static float spinYaw() { return spin; }

    /** The player's own HUD setting (F1), kept while the film hides every HUD, other mods' included. */
    private static Boolean guiHidden;

    private static void restoreGui() {
        if (guiHidden != null) hideHud(guiHidden);
        guiHidden = null;
    }

    /** The HUD hidden (F1): an option up to 26.1, the HUD's own state from 26.2. */
    private static boolean hudHidden() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.hud.isHidden();
        *///?} else
        return Minecraft.getInstance().options.hideGui;
    }

    private static void hideHud(boolean hidden) {
        //? if >=26.2 {
        /*if (hudHidden() != hidden) Minecraft.getInstance().gui.hud.toggle();
        *///?} else
        Minecraft.getInstance().options.hideGui = hidden;
    }

    public static boolean active() { return film != null || pending; }

    public static boolean waiting() { return pending; }

    /** How long the film has been waiting for the world, 0 when it is not waiting. */
    public static long waitingFor() { return pending ? Util.getMillis() - pendingSince : 0; }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { reset(); return; } // logged out (or not in yet)
        if (pending) {
            if (spinning) spin = (spin + 9) % 360;
            if (!ready(mc, p)) return;
            pending = false;
            spinning = false;
            start(mc, p);
            return;
        }
        if (film == null) return;
        // moved away by the server (a teleport, another dimension): the film's place is gone
        if (film.env.level != mc.level || p.position().distanceToSqr(film.env.anchor) > 64) { stop(true); return; }
        hideHud(true); // F1 cannot bring the HUD back mid-film
        if (skipAt != 0) {
            if (Util.getMillis() - skipAt > 350) stop(true);
            return;
        }
        // hold jump to skip; a tap is not enough, so nobody skips by accident
        if (mc.screen == null && mc.options.keyJump.isDown()) {
            if (holdStart == 0) holdStart = Util.getMillis();
            if (Util.getMillis() - holdStart > 900) skipAt = Util.getMillis();
        } else holdStart = 0;
        if (!mc.isPaused() && !film.tick()) stop(false);
    }

    private static boolean ready(Minecraft mc, LocalPlayer p) {
        long waited = Util.getMillis() - pendingSince;
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)) { pendingSince = Util.getMillis(); return false; }
        boolean built = terrainBuilt(mc, p.blockPosition()); // builds on while we wait
        if (waited < (pendingPreview ? 300 : 1200) || (!p.onGround() && !p.isInWater() && waited < 6000)) return false;
        if (!built && waited < 20000) return false; // a very slow world still gets its film, with what has arrived
        com.mojang.logging.LogUtils.getLogger().info("[cinematic_beginning] world ready after {} ms{}", waited, built ? "" : ", not all built");
        return true;
    }

    /**
     * Builds every piece of terrain within the render distance that is not built yet, wherever it lies. Vanilla only
     * builds what the camera faces, and the film's camera looks all round, where unbuilt chunks would pop in on screen.
     * True once every chunk in reach has arrived and is built.
     */
    private static boolean terrainBuilt(Minecraft mc, BlockPos at) {
        //? if >=26.2 {
        /*// 26.2 builds sections only from the frame's own list: the camera turn sees every side built (as for Sodium)
        Object area = null, builder = null;
        *///?} else {
        ViewArea area = ((cinematicarrival.mixin.LevelRendererAccess) mc.levelRenderer).cinematic_beginning$viewArea();
        SectionRenderDispatcher builder = mc.levelRenderer.getSectionRenderDispatcher();
        //?}
        ClientLevel level = mc.level;
        int reach = mc.options.getEffectiveRenderDistance(), cx = SectionPos.blockToSectionCoord(at.getX()), cz = SectionPos.blockToSectionCoord(at.getZ());
        if (area == null || builder == null || OTHER_TERRAIN) {
            // another terrain renderer builds its own way: every chunk first, then a turn round (see spinning)
            for (int dx = -reach; dx <= reach; dx++)
                for (int dz = -reach; dz <= reach; dz++)
                    if (dx * dx + dz * dz < reach * reach && level.getChunkSource().getChunk(cx + dx, cz + dz, false) == null) return false;
            spinning = true;
            int side = (int) (spin / 45) & 7;
            if (side != lastSide) { lastSide = side; quietTicks = 0; } // the new side's work is not queued yet
            if (!mc.levelRenderer.hasRenderedAllSections()) quietTicks = 0; // Sodium: its build queue is empty
            else if (++quietTicks >= 2) sidesBuilt |= 1 << side;
            return sidesBuilt == 0xFF;
        }
        //? if <26.2 {
        int lowest = SectionPos.blockToSectionCoord(at.getY() - 48); // deeper than this the camera never sees
        RenderRegionCache cache = new RenderRegionCache();
        boolean built = true;
        int queued = 0;
        for (SectionRenderDispatcher.RenderSection s : area.sections) {
            //? if >=1.21.11 {
            /*if (s.getSectionMesh() != net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED) continue;
            SectionPos sp = SectionPos.of(s.getSectionNode());
            *///?} else {
            if (s.compiled.get() != SectionRenderDispatcher.CompiledSection.UNCOMPILED) continue;
            SectionPos sp = SectionPos.of(s.getOrigin());
            //?}
            int dx = sp.x() - cx, dz = sp.z() - cz;
            if (sp.y() < lowest || dx * dx + dz * dz >= reach * reach) continue; // the server sends this whole circle
            LevelChunk chunk = level.getChunkSource().getChunk(sp.x(), sp.z(), false);
            if (chunk == null) { built = false; continue; } // not here yet
            if (chunk.getSection(chunk.getSectionIndexFromSectionY(sp.y())).hasOnlyAir()) continue; // only air, nothing to pop in
            built = false;
            // like vanilla: once its light is in; a few hundred a tick, so nothing waits on one huge batch
            //? if >=1.21.11 {
            /*if (s.isDirty() && queued < 400 && s.hasAllNeighbors()) { // like vanilla: once its neighbours are in
                //? if <26.3
                s.setFadeDuration(0); // built unseen: no fading in when the film shows it
                s.rebuildSectionAsync(cache);
            *///?} else {
            if (s.isDirty() && queued < 400 && level.getLightEngine().lightOnInSection(sp)) {
                s.rebuildSectionAsync(builder, cache);
            //?}
                s.setNotDirty();
                queued++;
            }
        }
        return built;
        //?} else
        /*throw new AssertionError(); // not reached: with no section grid the camera turn above answers*/
    }

    private static void start(Minecraft mc, LocalPlayer p) {
        Vec3 anchor = p.position();
        Film f;
        try {
            f = Director.direct(new Env(mc.level, anchor), pendingScene, pendingPreview, new Random());
        } catch (RuntimeException e) { // a broken scene must never leave the player stuck
            com.mojang.logging.LogUtils.getLogger().error("[cinematic_beginning] could not build the intro", e);
            f = null;
        }
        if (f == null) {
            //? if >=26.1 {
            /*if (pendingPreview) p.sendOverlayMessage(Component.translatable("cinematic_beginning.preview.unfit"));
            *///?} else
            if (pendingPreview) p.displayClientMessage(Component.translatable("cinematic_beginning.preview.unfit"), true);
            fadeFromBlackUntil = Util.getMillis() + 700;
            release();
            return;
        }
        film = f;
        mc.getToasts().clear(); // a toast still showing would sit over the film; new ones are refused meanwhile (ClientEvents)
        Config.LAST.set(f.id);
        cinematicarrival.api.FilmEvent.post(new cinematicarrival.api.FilmEvent.Start(f.id));
        if (guiHidden == null) guiHidden = hudHidden(); // the film hides all HUD, also what other mods draw (minimaps...)
        hideHud(true);
        if (pendingPreview) tellServer(true);
        // the view at the end of the film is the player's own view: face that way now, it is invisible meanwhile
        p.setYRot(f.finalYaw); p.yRotO = f.finalYaw;
        p.setXRot(f.finalPitch); p.xRotO = f.finalPitch;
        p.setYHeadRot(f.finalYaw); p.yHeadRotO = f.finalYaw;
        p.yBodyRot = f.finalYaw; p.yBodyRotO = f.finalYaw;
        mc.getMusicManager().stopPlaying();
        net.minecraft.sounds.SoundEvent track = Theme.music(f.id, f.music); // a theme may bring its own
        if (track != null && Config.MUSIC_VOLUME.get() > 0) {
            music = new MusicTrack(track, f.musicVolume * Config.MUSIC_VOLUME.get().floatValue());
            f.cue(f.musicAt, () -> mc.getSoundManager().play(music));
            f.finish(); // cue order
        }
        ActorRenderer.partAlpha = null;
    }

    /** Ends the film. Skipped: the screen is black now and fades back in on the player's view. */
    public static void stop(boolean skipped) {
        Film f = film;
        film = null;
        pending = false;
        spinning = false;
        restoreGui();
        skipAt = holdStart = 0;
        ActorRenderer.partAlpha = null;
        if (music != null) { music.fadeOut(skipped ? 1.2f : 4f); music = null; }
        endedAt = Util.getMillis();
        if (skipped) fadeFromBlackUntil = endedAt + 700;
        if (f != null) {
            release();
            cinematicarrival.api.FilmEvent.post(new cinematicarrival.api.FilmEvent.End(f.id, skipped));
        }
    }

    private static void release() {
        tellServer(false);
    }

    /** Only to a server that has the mod: a server without it would not know the message. */
    private static void tellServer(boolean playing) {
        var c = Minecraft.getInstance().getConnection();
        if (c == null) return;
        Network.FilmState m = new Network.FilmState(playing);
        //? if fabric && >=1.21 {
        /*if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(Network.FilmState.TYPE))
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(m);
        *///?} elif fabric {
        /*if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(cinematicarrival.CinematicArrival.id("film_state"))) {
            var b = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
            m.write(b);
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(cinematicarrival.CinematicArrival.id("film_state"), b);
        }
        *///?} elif forge {
        /*if (Network.CHANNEL.isRemotePresent(c.getConnection())) Network.CHANNEL.sendToServer(m);
        *///?} else {
        if (c.hasChannel(Network.FilmState.TYPE)) net.neoforged.neoforge.network.PacketDistributor.sendToServer(m);
        //?}
    }

    static void reset() {
        serverTexts = cinematicarrival.Network.Texts.NONE; // another server, other texts
        if (film != null) cinematicarrival.api.FilmEvent.post(new cinematicarrival.api.FilmEvent.End(film.id, true));
        film = null;
        pending = false;
        spinning = false;
        restoreGui();
        skipAt = holdStart = 0;
        ActorRenderer.partAlpha = null;
        music = null;
    }

    // ------------------------------------------------------------------ for the overlay

    /** Fraction of the skip hold done, 0..1. */
    public static float skipProgress() {
        if (skipAt != 0) return 1;
        return holdStart == 0 ? 0 : Math.min(1, (Util.getMillis() - holdStart) / 900f);
    }

    /** Extra black over the image: waiting, skipping, and the fade-in after a skip. */
    public static float extraBlack() {
        if (pending) return pendingPreview ? Math.min(1, (Util.getMillis() - pendingSince) / 250f) : 1;
        if (skipAt != 0) return Math.min(1, (Util.getMillis() - skipAt) / 300f);
        long now = Util.getMillis();
        return now < fadeFromBlackUntil ? (fadeFromBlackUntil - now) / 700f : 0;
    }

    /** HUD opacity: hidden during the film, fades back afterwards. */
    public static float hudAlpha() {
        if (active()) return 0;
        long since = Util.getMillis() - endedAt;
        return since > 900 ? 1 : Math.max(0, (since - 200) / 700f);
    }

    private FilmManager() {}
}
