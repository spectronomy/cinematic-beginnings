package cinematicarrival.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The player's stand-in. Scenes key its channels; on top of the keys it breathes, shifts its weight, blinks,
 * walks with feet matching the distance travelled, and turns its head toward what it looks at with a little lag.
 */
public final class Actor {
    public interface Ground { double y(double x, double z); }

    /** Something held in a hand, drawn in that hand's frame (vanilla held-item transform already applied). */
    public interface Held { void render(PoseStack pose, MultiBufferSource buffers, int light, float t); }
    public record Hold(float t0, float t1, HumanoidArm arm, Held what) {}

    public static final float STAND = 0.70f, SIT = 0.13f, LIE = 0.14f;
    /** Limb lengths in blocks: hip pivot to sole, hip pivot to shoulder pivot, shoulder pivot to palm. */
    public static final float LEG = 0.703f, TORSO = 0.586f, ARM = 0.57f;
    private static final float STEP = 0.72f; // blocks per footfall

    private final Map<P, Track> tracks = new EnumMap<>(P.class);
    public final List<Hold> holds = new ArrayList<>();
    public final Vec3 anchor;
    private final Ground ground;
    private float[] dist = new float[0]; // walked distance, sampled every 0.05 s
    private GroundMotion groundMotion;
    private final float[] blinks;
    private final float seed;

    private float lookYaw, lookPitch, lastT = -1;
    /** Keyed body channels pass through a critically damped spring, so no movement starts or stops with a jerk. */
    private static final P[] SMOOTHED = {P.YAW, P.Y, P.LEAN, P.ROLL, P.BEND, P.TWIST, P.HEAD_P, P.HEAD_Y, P.HEAD_R, P.SHRUG,
            P.RA_X, P.RA_Y, P.RA_Z, P.LA_X, P.LA_Y, P.LA_Z, P.RL_X, P.RL_Y, P.RL_Z, P.LL_X, P.LL_Y, P.LL_Z};
    private static final float STIFF = 20; // rad/s: about a tenth of a second of lag
    private final float[] smX = new float[P.values().length], smV = new float[P.values().length];
    private float smT = -1;
    /** Where the hands were when last drawn (world), and when; held props use them. */
    public Vec3 handR, handL;
    public float handT = -1;

    public Actor(Vec3 anchor, Ground ground, Random r) {
        this.anchor = anchor;
        this.ground = ground;
        for (P p : P.values()) tracks.put(p, new Track(p.def));
        blinks = new float[80];
        float t = 1.5f + r.nextFloat() * 2;
        for (int i = 0; i < blinks.length; i++) { blinks[i] = t; t += 1.8f + r.nextFloat() * 3.6f; }
        seed = r.nextFloat() * 100;
    }

    public Track track(P p) { return tracks.get(p); }

    public Actor start(P p, float v) { tracks.get(p).set(v); return this; }

    public Actor to(float t, float dur, Ease e, P p, float v) { tracks.get(p).to(t, dur, v, e); return this; }

    /** Several channels at once: to(t, dur, ease, P.A, 1, P.B, 2 ...). */
    public Actor to(float t, float dur, Ease e, Object... pv) {
        for (int i = 0; i < pv.length; i += 2) tracks.get((P) pv[i]).to(t, dur, ((Number) pv[i + 1]).floatValue(), e);
        return this;
    }

    public Actor pose(float t, float dur, Ease e, Pose pose) {
        pose.values.forEach((p, v) -> tracks.get(p).to(t, dur, v, e));
        return this;
    }

    public Actor startPose(Pose pose) {
        pose.values.forEach((p, v) -> tracks.get(p).set(v));
        return this;
    }

    public float at(P p, float t) { return tracks.get(p).at(t); }

    /** Turn the head (and a bit of the chest) toward a point, anchor relative. */
    public Actor look(float t, float dur, Vec3 rel) {
        to(t, dur, Ease.IN_OUT, P.LX, (float) rel.x, P.LY, (float) rel.y, P.LZ, (float) rel.z);
        return to(t, Math.min(dur, 0.6f), Ease.IN_OUT, P.LOOK, 1);
    }

    public Actor lookAway(float t, float dur) { return to(t, dur, Ease.IN_OUT, P.LOOK, 0); }

    public Actor hold(float t0, float t1, HumanoidArm arm, Held what) { holds.add(new Hold(t0, t1, arm, what)); return this; }

    /** Yaw facing from the hips' position at t toward (x, z), anchor relative. */
    public float yawTo(float t, double x, double z) {
        return (float) Math.toDegrees(Math.atan2(-(x - at(P.X, t)), z - at(P.Z, t)));
    }

    /** Turn to face a yaw by the shortest way. */
    public Actor turn(float t, float dur, float yaw) {
        float from = at(P.YAW, t + dur);
        return to(t, dur, Ease.IN_OUT, P.YAW, from + Mth.wrapDegrees(yaw - from));
    }

    /** Walk the hips from where they are at t0 to (x, z), facing the way of travel. Returns the arrival time. */
    public float walk(float t0, double x, double z, float speed) {
        float sx = at(P.X, t0), sz = at(P.Z, t0);
        double d = Math.hypot(x - sx, z - sz);
        if (d < 0.02) return t0;
        float dur = (float) Math.max(0.6, d / Math.max(0.1f, speed) / 0.8);
        float want = yawTo(t0, x, z), from = at(P.YAW, t0);
        float angle = Math.abs(Mth.wrapDegrees(want - from));
        float turnDur = angle < 8 ? 0 : 0.4f + angle / 260f;
        turn(t0, turnDur, want);
        float go = t0 + turnDur * 0.9f;
        to(go, dur, Ease.WALK, P.X, (float) x, P.Z, (float) z);
        return go + dur;
    }

    /** Must be called once all keys are in. */
    public void finish(float duration) {
        int n = (int) (duration * 20) + 60;
        dist = new float[n];
        float px = at(P.X, 0), pz = at(P.Z, 0);
        for (int i = 1; i < n; i++) {
            float t = i / 20f, x = at(P.X, t), z = at(P.Z, t);
            dist[i] = dist[i - 1] + (float) Math.hypot(x - px, z - pz);
            px = x; pz = z;
        }
        groundMotion = new GroundMotion(duration, t -> ground.y(anchor.x + at(P.X, (float) t), anchor.z + at(P.Z, (float) t)));
    }

    public float walked(float t) {
        if (dist.length < 2) return 0;
        float f = Mth.clamp(t * 20, 0, dist.length - 1.001f);
        int i = (int) f;
        return Mth.lerp(f - i, dist[i], dist[i + 1]);
    }

    public float speed(float t) { return (walked(t + 0.05f) - walked(t - 0.05f)) / 0.1f; }

    /** Footfall counter: it ticks up each time a foot lands. */
    public int steps(float t) { return (int) Math.floor(walked(t) / STEP + 0.5f); }

    public Vec3 hips(float t) { return hipsOf(t, null); }

    /**
     * Where the hips are (world), from evaluated channels v (what is drawn) or, with v null, from the keys. Free:
     * X/Z, and Y above the ground (GROUND 1) or the anchor (GROUND 0). Planted: above the feet at the legs' angles.
     */
    public Vec3 hipsOf(float t, float[] v) {
        double x = anchor.x + val(v, P.X, t), z = anchor.z + val(v, P.Z, t);
        float g = val(v, P.GROUND, t);
        double floor = groundMotion == null ? ground.y(x, z) : groundMotion.at(t);
        double y = Mth.lerp(g, anchor.y, floor) + val(v, P.Y, t);
        float p = val(v, P.PLANT, t);
        if (p > 0.001f) {
            double[] legs = legs(val(v, P.LEAN, t), val(v, P.RL_X, t), val(v, P.LL_X, t));
            double yr = Math.toRadians(val(v, P.YAW, t)), fx = -Math.sin(yr), fz = Math.cos(yr);
            x = Mth.lerp(p, x, anchor.x + val(v, P.FX, t) - fx * legs[1]);
            z = Mth.lerp(p, z, anchor.z + val(v, P.FZ, t) - fz * legs[1]);
            y = Mth.lerp(p, y, anchor.y + val(v, P.FY, t) + legs[0]);
        }
        return new Vec3(x, y, z);
    }

    /** {height of the hips above the feet, how far ahead of the hips the feet are}, averaged over both legs. */
    public static double[] legs(float lean, float rightX, float leftX) {
        double r = Math.toRadians(-(lean + rightX)), l = Math.toRadians(-(lean + leftX)); // each leg's angle forward from straight down
        return new double[]{LEG * (Math.cos(r) + Math.cos(l)) / 2, LEG * (Math.sin(r) + Math.sin(l)) / 2};
    }

    private float val(float[] v, P p, float t) { return v != null ? v[p.ordinal()] : at(p, t); }

    /** Feet stay where they are at t from now on; the hips follow the legs. */
    public Actor plant(float t) {
        Vec3 h = hips(t);
        double[] legs = legs(at(P.LEAN, t), at(P.RL_X, t), at(P.LL_X, t));
        Vec3 f = forward(t);
        set(t, P.FX, (float) (h.x + f.x * legs[1] - anchor.x));
        set(t, P.FZ, (float) (h.z + f.z * legs[1] - anchor.z));
        set(t, P.FY, (float) (h.y - legs[0] - anchor.y));
        return set(t, P.PLANT, 1);
    }

    /** Back to free hips at t, continuing exactly where the planted ones are (on the ground if ground is true). */
    public Actor unplant(float t, boolean onGround) {
        Vec3 h = hips(t);
        set(t, P.X, (float) (h.x - anchor.x));
        set(t, P.Z, (float) (h.z - anchor.z));
        set(t, P.GROUND, onGround ? 1 : 0);
        set(t, P.Y, (float) (h.y - (onGround ? ground.y(h.x, h.z) : anchor.y)));
        return set(t, P.PLANT, 0);
    }

    /** A value that holds from t on (no tween). */
    public Actor set(float t, P p, float v) { tracks.get(p).to(t, 1e-4f, v, Ease.LINEAR); return this; }

    /** Rough head position, good enough for cameras and gazes. */
    public Vec3 head(float t) {
        Vec3 h = hips(t);
        float lean = at(P.LEAN, t) + at(P.BEND, t);
        double up = 0.95 * Math.cos(Math.toRadians(lean)), fwd = 0.95 * Math.sin(Math.toRadians(lean));
        return h.add(forward(t).scale(fwd)).add(0, up, 0);
    }

    /** Where the eyes are, anchor relative: for a camera that sees what the actor sees. */
    public Vec3 eyes(float t) { return head(t).add(forward(t).scale(0.06)).add(0, 0.16, 0).subtract(anchor); }

    /** Between the two hands as last drawn at t (world), or the fallback if they were not drawn this frame. */
    public Vec3 hands(float t, Vec3 fallback) {
        return handR != null && handL != null && handT == t ? handR.add(handL).scale(0.5) : fallback;
    }

    public Vec3 forward(float t) {
        double yr = Math.toRadians(at(P.YAW, t));
        return new Vec3(-Math.sin(yr), 0, Math.cos(yr));
    }

    /** Anchor-relative point in the actor's frame at time t: right, up, forward. */
    public Vec3 local(float t, double right, double up, double fwd) {
        Vec3 f = forward(t);
        Vec3 r = new Vec3(-f.z, 0, f.x);
        Vec3 h = hips(t).subtract(anchor);
        return h.add(r.scale(right)).add(f.scale(fwd)).add(0, up, 0);
    }

    /** Final channel values for a frame, procedural layers included. */
    public float[] evaluate(float t, boolean blinking) {
        P[] ps = P.values();
        float[] v = new float[ps.length];
        for (P p : ps) v[p.ordinal()] = tracks.get(p).at(t);
        smooth(v, t);

        float gait = Mth.clamp(speed(t) / 1.3f, 0, 1) * v[P.GAIT.ordinal()];
        float phase = walked(t) / STEP * Mth.PI;
        float s = Mth.sin(phase);
        float standing = Mth.clamp((v[P.Y.ordinal()] - 0.45f) / 0.25f, 0, 1) * v[P.GROUND.ordinal()];
        gait *= standing;

        // walk cycle: legs swing, arms counter-swing, hips bob and sway, chest counter-rotates
        add(v, P.RL_X, s * 29 * gait);
        add(v, P.LL_X, -s * 29 * gait);
        add(v, P.RA_X, -s * 16 * gait);
        add(v, P.LA_X, s * 16 * gait);
        add(v, P.Y, (Mth.cos(2 * phase) * 0.018f - 0.012f) * gait);
        add(v, P.ROLL, s * 1.1f * gait);
        add(v, P.TWIST, -s * 3 * gait);
        add(v, P.LEAN, 2 * gait);
        // Swing feet clear the terrain; the supporting leg reaches toward the actual surface.
        if (standing > 0.5f) {
            foot(v, P.RL_X, P.RF_LIFT, -0.11, phase, gait, t);
            foot(v, P.LL_X, P.LF_LIFT, 0.11, phase + Mth.PI, gait, t);
        }

        // breathing, idle weight shifting and the small restless movements of a head
        float breath = v[P.BREATH.ordinal()];
        float b = Mth.sin(t * 1.75f + seed);
        add(v, P.SHRUG, b * 0.25f * breath);
        add(v, P.RA_Z, (b * 1.2f + 1.5f) * breath);
        add(v, P.LA_Z, (b * 1.2f + 1.5f) * breath);
        add(v, P.HEAD_P, -b * 0.8f * breath);
        float idle = (1 - gait) * standing;
        add(v, P.ROLL, (Mth.sin(t * 0.55f + seed) * 0.9f + Mth.sin(t * 1.3f + seed * 2) * 0.3f) * idle);
        add(v, P.HEAD_Y, Mth.sin(t * 0.37f + seed * 3) * 2.2f + Mth.sin(t * 1.9f + seed) * 0.6f);
        add(v, P.HEAD_P, Mth.sin(t * 0.61f + seed * 5) * 1.2f);

        // gaze: the head follows the target with a short lag, the chest takes part of a big turn
        float look = v[P.LOOK.ordinal()];
        float dt = lastT < 0 || t < lastT || t - lastT > 0.5f ? 1 : t - lastT;
        lastT = t;
        if (look > 0.001f) {
            Vec3 head = head(t);
            double dx = anchor.x + v[P.LX.ordinal()] - head.x, dy = anchor.y + v[P.LY.ordinal()] - head.y, dz = anchor.z + v[P.LZ.ordinal()] - head.z;
            float wantYaw = Mth.clamp(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - v[P.YAW.ordinal()]), -100, 100);
            float wantPitch = Mth.clamp((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))) - v[P.LEAN.ordinal()] - v[P.BEND.ordinal()], -55, 65);
            float k = 1 - (float) Math.exp(-dt * 4.5f);
            lookYaw += (wantYaw - lookYaw) * k;
            lookPitch += (wantPitch - lookPitch) * k;
            float chest = Mth.clamp(lookYaw * 0.3f, -30, 30);
            add(v, P.TWIST, chest * look);
            add(v, P.HEAD_Y, (lookYaw - chest) * look);
            add(v, P.HEAD_P, lookPitch * look);
        }

        if (blinking) {
            float lid = 0;
            for (float bt : blinks) {
                float d = t - bt;
                if (d < -0.2f) break;
                if (d >= 0 && d < 0.17f) lid = Math.max(lid, Mth.sin(d / 0.17f * Mth.PI));
            }
            v[P.EYES.ordinal()] = Math.max(v[P.EYES.ordinal()], lid);
        }
        return v;
    }

    private void foot(float[] v, P leg, P lift, double side, float phase, float gait, float t) {
        double yaw = Math.toRadians(v[P.YAW.ordinal()]);
        double angle = Math.toRadians(v[leg.ordinal()] + v[P.LEAN.ordinal()]);
        double forward = -Math.sin(angle) * LEG;
        double x = anchor.x + v[P.X.ordinal()] - Math.sin(yaw) * forward + Math.cos(yaw) * side;
        double z = anchor.z + v[P.Z.ordinal()] + Math.cos(yaw) * forward + Math.sin(yaw) * side;
        double floor = groundMotion == null ? ground.y(x, z) : groundMotion.at(t);
        float support = (float) Mth.clamp(ground.y(x, z) - floor, -0.28, 0.42);
        float swing = Math.max(0, Mth.cos(phase)) * 0.09f * gait;
        add(v, lift, support * v[P.GROUND.ordinal()] + swing);
    }

    private void smooth(float[] v, float t) {
        float dt = smT < 0 || t < smT || t - smT > 0.25f ? -1 : t - smT;
        smT = t;
        for (P p : SMOOTHED) {
            int i = p.ordinal();
            if (dt < 0) { smX[i] = v[i]; smV[i] = 0; continue; } // first frame or a jump in time: start there
            for (float left = dt; left > 1e-6f; ) {
                float h = Math.min(left, 1 / 120f);
                float acc = STIFF * STIFF * (v[i] - smX[i]) - 2 * STIFF * smV[i];
                smV[i] += acc * h;
                smX[i] += smV[i] * h;
                left -= h;
            }
            v[i] = smX[i];
        }
    }

    private static void add(float[] v, P p, float d) { v[p.ordinal()] += d; }
}
