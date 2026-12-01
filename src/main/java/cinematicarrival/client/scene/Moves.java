package cinematicarrival.client.scene;

import cinematicarrival.client.anim.Actor;
import cinematicarrival.client.anim.Ease;
import cinematicarrival.client.anim.P;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * The actor's repertoire. Each move starts at t, leaves the actor in a clean pose and returns when it is done.
 * Most have small random variations in timing and amplitude so the same scene never plays exactly twice.
 */
public final class Moves {
    static float v(Random r, float base, float spread) { return base + (r.nextFloat() * 2 - 1) * spread; }

    /** Raises both hands, looks at them, turns them over. */
    public static float lookAtHands(Film f, float t) {
        Actor a = f.actor;
        Random r = f.rnd;
        a.lookAway(t, 0.4f);
        f.rustle(t, 0.6f);
        a.to(t, 0.8f, Ease.IN_OUT, P.RA_X, -68, P.LA_X, -64, P.RA_Y, -22, P.LA_Y, -22, P.RA_Z, 0, P.LA_Z, 0, P.HEAD_P, 34, P.HEAD_Y, 0, P.BEND, 4);
        t += 0.9f;
        // turns them over, slowly, then again
        a.to(t, 0.7f, Ease.IN_OUT, P.RA_Y, 18, P.LA_Y, 14, P.RA_X, -74);
        a.to(t + 0.3f, 0.6f, Ease.IN_OUT, P.HEAD_R, v(r, 7, 3));
        t += 1.0f;
        a.to(t, 0.6f, Ease.IN_OUT, P.RA_Y, -26, P.LA_Y, -20, P.HEAD_R, 0, P.LA_X, -76);
        t += 0.8f;
        // A held moment to recognise their own hands; rigid vanilla arms do not have wrists to flex.
        t += 0.5f;
        a.to(t, 0.8f, Ease.IN_OUT, P.RA_X, 0, P.LA_X, 0, P.RA_Y, 0, P.LA_Y, 0, P.HEAD_P, 0, P.BEND, 0);
        return t + 0.8f;
    }

    /** Looks left, right and ahead across the landscape around a central yaw. */
    public static float lookAround(Film f, float t, float yaw, boolean big) {
        Actor a = f.actor;
        Random r = f.rnd;
        Vec3 h = a.head(t).subtract(f.env.anchor);
        float first = r.nextBoolean() ? 1 : -1;
        float span = big ? 70 : 45;
        a.look(t, 0.9f, h.add(Env.dir(yaw + first * v(r, span, 10)).scale(10)).add(0, v(r, 0.5f, 1.2f), 0));
        t += v(r, 1.5f, 0.3f);
        a.look(t, 1.1f, h.add(Env.dir(yaw - first * v(r, span, 12)).scale(10)).add(0, v(r, 0, 1), 0));
        t += v(r, 1.6f, 0.3f);
        a.look(t, 0.9f, h.add(Env.dir(yaw).scale(14)).add(0, v(r, 0.5f, 0.8f), 0));
        return t + 1.0f;
    }

    /** Turns on the spot with small steps (feet lift and land) instead of spinning like a statue. */
    public static float turnInPlace(Film f, float t, float yaw) {
        Actor a = f.actor;
        float from = a.at(P.YAW, t);
        float delta = net.minecraft.util.Mth.wrapDegrees(yaw - from);
        if (Math.abs(delta) < 8) { a.turn(t, 0.45f, yaw); return t + 0.45f; }
        int steps = Math.max(1, Math.round(Math.abs(delta) / 55));
        float beat = 0.42f, dur = 0.3f + steps * beat;
        a.to(t, 0.3f, Ease.IN_OUT, P.HEAD_Y, Math.signum(delta) * 15);
        a.to(t + 0.3f, dur - 0.3f, Ease.IN_OUT, P.HEAD_Y, 0);
        a.to(t, dur, Ease.IN_OUT, P.YAW, from + delta);
        for (int i = 0; i < steps; i++) {
            float s = t + 0.16f + i * beat;
            P leg = (i % 2 == 0) == delta > 0 ? P.RL_X : P.LL_X;
            P lift = leg == P.RL_X ? P.RF_LIFT : P.LF_LIFT;
            a.to(s, 0.18f, Ease.IN_OUT, lift, 0.075f, leg, -7, P.ROLL, leg == P.RL_X ? -1.5f : 1.5f);
            a.to(s + 0.18f, 0.22f, Ease.IN_OUT, lift, 0, leg, 0, P.ROLL, 0);
            Vec3 foot = a.local(s + 0.4f, 0, -0.7, 0);
            f.cue(s + 0.4f, () -> stepSound(f, foot));
        }
        return t + dur;
    }

    public static void stepSound(Film f, Vec3 rel) {
        Vec3 w = f.env.world(rel);
        var pos = net.minecraft.core.BlockPos.containing(w.x, f.env.ground(w.x, w.z) - 0.2, w.z);
        var s = f.env.level.getBlockState(pos);
        if (s.isAir()) return;
        var type = /*? if fabric {*//*s.getSoundType()*//*?} else {*/s.getSoundType(f.env.level, pos, null)/*?}*/;
        f.play(type.getStepSound(), rel, type.getVolume() * 0.18f, type.getPitch());
    }

    /**
     * The usual last beat: a slow push in over the shoulder toward the view, then into the player's eyes.
     * The actor must stand at the anchor facing f.finalYaw from t on.
     */
    public static float ending(Film f, float t, float hold) {
        Actor a = f.actor;
        Vec3 head = a.head(t).subtract(f.env.anchor);
        boolean right = f.rnd.nextBoolean();
        Vec3 from = Cams.shoulder(f.env, head, f.finalYaw, right, 2.6);
        Vec3 to = Cams.shoulder(f.env, head, f.finalYaw, right, 1.6);
        Vec3 view = head.add(Vec3.directionFromRotation(f.finalPitch, f.finalYaw).scale(30));
        f.shot(t, t + hold + 1.5f).from(from).to(to).look(view.add(0, 1.5, 0)).lookTo(view).blend(1.4f).fov(52, 58).shake(0.25f);
        a.look(t, 0.8f, view);
        f.handoff(t + hold, 1.8f);
        return f.duration;
    }

    private Moves() {}
}
