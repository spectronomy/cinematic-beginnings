package cinematicarrival.client.scene;

import cinematicarrival.client.Config;
import cinematicarrival.client.anim.Actor;
import cinematicarrival.client.anim.Ease;
import cinematicarrival.client.anim.P;
import cinematicarrival.client.anim.Track;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * A built scene: the actor's performance, the camera shots, timed cues (sounds, lines, effects), props and
 * screen overlays. Scenes fill it in; then it plays on the client clock, which stops while the game is paused.
 */
public final class Film {
    /** Something drawn in the world for the scene only (never a real block or entity). */
    public interface Prop {
        void render(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float t);
        default void tick(float t) {}
        /** Called each frame before the actor is drawn. */
        default void prepare(float t) {}
    }
    /** Something drawn on screen, under the letterbox bars. */
    public interface Overlay { void render(GuiGraphics g, float t, int w, int h); }
    public record Line(float t0, float t1, Component text, boolean narrator) {}
    private record Cue(float t, Runnable run) {}

    public final String id;
    public final Env env;
    public final Actor actor;
    public final Random rnd;
    public final boolean preview;
    public final List<Shot> shots = new ArrayList<>();
    public final List<Prop> props = new ArrayList<>();
    public final List<Overlay> overlays = new ArrayList<>();
    public final List<Line> lines = new ArrayList<>();
    private final List<Cue> cues = new ArrayList<>();

    /** Screen effects: black over everything, eyelids closing in from top and bottom, letterbox bars, the void of the First Creation. */
    public final Track black = new Track(1), lids = new Track(0), bars = new Track(1), voidness = new Track(0), warm = new Track(0);
    /** Fog color while the void is up, and whether the actor's eyelids are drawn at all. */
    public int voidColor = 0x000000;
    public boolean hideActor;
    /** Above 0.5: the camera is the actor's own eyes; as in vanilla first person only the arms and what they hold are drawn. */
    public final Track pov = new Track(0);
    public float finalYaw, finalPitch = 4;
    public float duration;
    public Holder<SoundEvent> music;
    public float musicAt = 0.5f, musicVolume = 0.55f;

    private final float seed;
    private int ticks, cueIndex, lastSteps;
    private float handoffAt = Float.MAX_VALUE;
    private Shot.Cam lastCam;
    /** Calm camera: how dark the fade between two shots is right now (HudOverlay draws it). */
    public float transitionDark;

    public Film(String id, Env env, Random rnd, boolean preview) {
        this.id = id;
        this.env = env;
        this.rnd = rnd;
        this.preview = preview;
        this.actor = new Actor(env.anchor, env::ground, rnd);
        this.seed = rnd.nextFloat() * 50;
    }

    // ------------------------------------------------------------------ building

    public Shot shot(float t0, float t1) {
        Shot s = new Shot(t0, t1);
        shots.add(s);
        return s;
    }

    public void cue(float t, Runnable r) { cues.add(new Cue(t, r)); }

    public void sound(float t, Holder<SoundEvent> s, Vec3 rel, float vol, float pitch) { sound(t, s.value(), rel, vol, pitch); }

    public void sound(float t, SoundEvent s, Vec3 rel, float vol, float pitch) {
        cue(t, () -> play(s, rel, vol, pitch));
    }

    /** Fabric rustle on the actor: clothes moving with a gesture. */
    public void rustle(float t, float vol) {
        cue(t, () -> play(net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER/*? if >=1.21 {*/.value()/*?}*/, actor.hips(t).subtract(env.anchor), vol * 0.32f,
                1.25f + rnd.nextFloat() * 0.3f));
    }

    /**
     * A line, picked at random from its variants: translation keys key.0, key.1 ... A key with a dot is used as it is
     * (an addon's own, "mymod.line.greeting"); a plain one is this mod's ("unknown": cinematic_beginning.line.unknown).
     * Returns when it is off screen.
     */
    public float say(float t, String key, int variants, boolean narrator) {
        if (!Config.DIALOGUE.get()) return t;
        java.util.List<String> own = Config.customLines(key);
        String base = key.indexOf('.') >= 0 ? key : "cinematic_beginning.line." + key;
        Component text = own.isEmpty() ? Component.translatable(base + "." + rnd.nextInt(variants))
                : Component.literal(own.get(rnd.nextInt(own.size())));
        float dur = Mth.clamp(text.getString().length() * 0.085f + 1.4f, 2.2f, 5.5f);
        lines.add(new Line(t, t + dur, text, narrator));
        return t + dur;
    }

    /** The picture dips nearly to black and back around t: a soft cut. */
    public void dip(float t, float half) {
        black.to(t - half, half, 0.95f, Ease.IN_OUT);
        black.to(t, half, 0, Ease.IN_OUT);
    }

    /** Final camera move into the player's own eyes; the film ends when it lands. */
    public void handoff(float t0, float dur) {
        Vec3 eye = new Vec3(0, Minecraft.getInstance().player.getEyeHeight(), 0);
        Vec3 look = eye.add(Vec3.directionFromRotation(finalPitch, finalYaw).scale(10));
        shot(t0, t0 + dur).from(eye).look(look).blend(dur, Ease.IN_OUT).shake(0).fov(Minecraft.getInstance().options.fov().get());
        handoffAt = t0;
        duration = t0 + dur;
        bars.to(t0 + dur * 0.3f, dur * 0.7f, 0, Ease.IN_OUT);
    }

    public void finish() {
        cues.sort(Comparator.comparingDouble(Cue::t));
        shots.sort(Comparator.comparingDouble(s -> s.t0));
        actor.finish(duration);
    }

    // ------------------------------------------------------------------ playing

    public float time(float partial) { return Math.min(duration, (ticks + partial) / 20f); }

    public float handoffProgress(float t) { return t < handoffAt ? 0 : Mth.clamp((t - handoffAt) / (duration - handoffAt), 0, 1); }

    /** One client tick (not called while paused). Returns false once the film is over. */
    public boolean tick() {
        ticks++;
        float t = ticks / 20f;
        while (cueIndex < cues.size() && cues.get(cueIndex).t <= t) cues.get(cueIndex++).run.run();
        for (Prop p : props) p.tick(t);
        int steps = actor.steps(t);
        if (steps != lastSteps && actor.at(P.Y, t) > 0.45f && actor.at(P.GROUND, t) > 0.5f) footstep(t);
        lastSteps = steps;
        return t < duration;
    }

    private void footstep(float t) {
        Vec3 hips = actor.hips(t);
        BlockPos below = BlockPos.containing(hips.x, env.ground(hips.x, hips.z) - 0.2, hips.z);
        BlockState s = env.level.getBlockState(below);
        if (s.isAir()) return;
        SoundType type = /*? if fabric {*//*s.getSoundType()*//*?} else {*/s.getSoundType(env.level, below, null)/*?}*/;
        play(type.getStepSound(), hips.subtract(env.anchor).add(0, -0.7, 0), type.getVolume() * 0.22f, type.getPitch() * (0.92f + rnd.nextFloat() * 0.12f));
    }

    public void play(SoundEvent s, Vec3 rel, float vol, float pitch) {
        float v = vol * Config.EFFECTS_VOLUME.get().floatValue();
        if (v <= 0.001f) return;
        Vec3 w = env.world(rel);
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(s, SoundSource.AMBIENT, v, pitch, RandomSource.create(rnd.nextLong()), w.x, w.y, w.z));
    }

    /** Camera for this frame, kept out of walls. */
    public Shot.Cam camera(float t) {
        Shot cur = null, prev = null;
        for (Shot s : shots) {
            if (s.t0 > t) break;
            prev = cur;
            cur = s;
        }
        if (cur == null) cur = shots.get(0);
        Shot.Cam c = cur.eval(t, seed);
        transitionDark = 0;
        if (prev != null && cur.blend > 0 && t < cur.t0 + cur.blend && Config.CALM.get()) {
            // calm camera: never a flight between shots, a soft fade through black with the cut hidden at its darkest
            float u = Mth.clamp((t - cur.t0) / cur.blend, 0, 1);
            transitionDark = Mth.sin(u * Mth.PI);
            if (u < 0.5f) c = prev.eval(t, seed);
        } else if (prev != null && cur.blend > 0 && t < cur.t0 + cur.blend) {
            float k = cur.blendEase.apply((t - cur.t0) / cur.blend);
            // the flight into the eyes ends inside the head on purpose; every other blend goes round the hero
            c = handoffProgress(t) > 0 ? prev.eval(t, seed).lerp(c, k) : swing(cur, prev.eval(t, seed), c, k, actor.head(t).subtract(env.anchor));
        }
        c = new Shot.Cam(keepOutOfWalls(c.pos(), t), c.yaw(), c.pitch(), c.roll(), c.fov());
        lastCam = c;
        return c;
    }

    public Shot.Cam lastCamera() { return lastCam; }

    /**
     * A blend from one shot to the next. Where the straight path would run through the hero (from behind them to
     * their face, say), the camera swings round them instead and keeps them in frame all the way.
     */
    private static Shot.Cam swing(Shot shot, Shot.Cam a, Shot.Cam b, float k, Vec3 head) {
        Shot.Cam line = a.lerp(b, k);
        Vec3 da = a.pos().subtract(head), db = b.pos().subtract(head), ab = db.subtract(da);
        double s = ab.lengthSqr() < 1e-6 ? 0 : Mth.clamp(-da.dot(ab) / ab.lengthSqr(), 0, 1);
        float w = (float) Mth.clamp((2.6 - da.add(ab.scale(s)).length()) / 0.8, 0, 1); // how close the straight path comes
        if (w <= 0) return line;
        double from = Math.atan2(da.z, da.x), turn = Mth.wrapDegrees(Math.toDegrees(Math.atan2(db.z, db.x) - from));
        // the way round is chosen once: half way round, the shorter way could flip from one frame to the next
        // (a small turn has only one sensible way, whatever its sign does)
        if (shot.swingWay == 0) shot.swingWay = turn >= 0 ? 1 : -1;
        if (turn * shot.swingWay < 0 && Math.abs(turn) > 90) turn += 360 * shot.swingWay;
        double ang = from + Math.toRadians(turn) * k, r = Mth.lerp(k, Math.hypot(da.x, da.z), Math.hypot(db.x, db.z));
        // a big swing rises a little through its middle, like a crane: over tall grass and bushes rather than through them
        double rise = Math.sin(Math.PI * k) * 0.7 * Math.min(1, Math.abs(turn) / 120);
        Vec3 pos = head.add(Math.cos(ang) * r, Mth.lerp(k, da.y, db.y) + rise, Math.sin(ang) * r);
        // each shot's aim relative to the hero, blended: the swing never looks away from them
        float yaw = aimYaw(pos, head) + Mth.lerp(k, Mth.wrapDegrees(a.yaw() - aimYaw(a.pos(), head)), Mth.wrapDegrees(b.yaw() - aimYaw(b.pos(), head)));
        float pitch = aimPitch(pos, head) + Mth.lerp(k, a.pitch() - aimPitch(a.pos(), head), b.pitch() - aimPitch(b.pos(), head));
        return line.lerp(new Shot.Cam(pos, yaw, pitch, line.roll(), line.fov()), w);
    }

    private static float aimYaw(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)); }

    private static float aimPitch(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
    }

    private Vec3 keepOutOfWalls(Vec3 rel, float t) {
        if (handoffProgress(t) > 0.85f) return rel; // landing in the player's own eyes, which are free by definition
        Vec3 head = actor.head(t);
        Vec3 cam = env.world(rel);
        if (cam.distanceTo(head) > 24) return rel;
        // only a lens inside a block is a problem (it would see through the terrain); leaves or a trunk between
        // the camera and the hero are just foreground, and pulling in for them would jump to the back of the head
        BlockPos bp = BlockPos.containing(cam);
        if (env.level.getBlockState(bp).getCollisionShape(env.level, bp).isEmpty()) return rel;
        HitResult hit = env.level.clip(new ClipContext(head, cam, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.MISS) return rel;
        Vec3 d = cam.subtract(head);
        double safe = Math.max(0.3, hit.getLocation().distanceTo(head) - 0.25);
        return head.add(d.normalize().scale(safe)).subtract(env.anchor);
    }

    public int ticks() { return ticks; }
}
