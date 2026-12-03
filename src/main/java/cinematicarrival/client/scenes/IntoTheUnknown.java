package cinematicarrival.client.scenes;

import cinematicarrival.client.anim.Actor;
import cinematicarrival.client.anim.Ease;
import cinematicarrival.client.anim.P;
import cinematicarrival.client.anim.Pose;
import cinematicarrival.client.render.Rift;
import cinematicarrival.client.scene.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * Into the Unknown. A seam of light tears open into a rift; someone stumbles out of it, catches their balance,
 * turns as it starts to close, reaches for it, too late. Then a look at their hands, and at where they are.
 */
public final class IntoTheUnknown implements Scene {
    @Override public String id() { return "intotheunknown"; }

    @Override
    public int suitability(Env env) { return 3; }

    /** Three free blocks for the rift; grass and flowers may stand in it (the view check counted them as walls). */
    private static boolean roomAbove(Env env, Vec3 p) {
        net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(env.world(p.add(0, env.groundRel(p) + 0.01, 0)));
        for (int dy = 0; dy < 3; dy++)
            if (!env.level.getBlockState(b.above(dy)).getCollisionShape(env.level, b.above(dy)).isEmpty()) return false;
        return true;
    }

    /** How far out of the rift (facing yaw) the stumble ends; the reach goes back to 1.1. */
    private static final double OUT = 1.7;

    /**
     * How far the ground strays from the rift's own ground over the way out of it, where the actor stumbles, turns and
     * reaches (walked three times), a body's width wide.
     */
    static double exitUneven(Env env, Vec3 p, float yaw) {
        Vec3 out = Env.dir(yaw).scale(OUT + 0.2), side = new Vec3(-out.z, 0, out.x).normalize().scale(0.3);
        double h0 = env.column(net.minecraft.util.Mth.floor(env.anchor.x + p.x), net.minecraft.util.Mth.floor(env.anchor.z + p.z)), worst = 0;
        for (int i = 0; i <= 8; i++)
            for (int s = -1; s <= 1; s++) {
                Vec3 q = p.add(out.scale(i / 8.0)).add(side.scale(s));
                double h = env.column(net.minecraft.util.Mth.floor(env.anchor.x + q.x), net.minecraft.util.Mth.floor(env.anchor.z + q.z));
                worst = Math.max(worst, Double.isNaN(h) || Double.isNaN(h0) ? 9 : Math.abs(h - h0));
            }
        return worst;
    }

    /** How far the ground strays from the level where play begins, over the way from p to it, a body's width wide. */
    static double uneven(Env env, Vec3 p) {
        Vec3 side = new Vec3(-p.z, 0, p.x).normalize().scale(0.3);
        double worst = 0;
        for (int i = 0; i <= 12; i++)
            for (int s = -1; s <= 1; s++) {
                Vec3 q = p.scale(1 - i / 12.0).add(side.scale(s));
                double h = env.column(net.minecraft.util.Mth.floor(env.anchor.x + q.x), net.minecraft.util.Mth.floor(env.anchor.z + q.z));
                worst = Math.max(worst, Double.isNaN(h) ? 9 : Math.abs(h - env.anchor.y));
            }
        return worst;
    }

    @Override
    public void build(Film f) {
        Env env = f.env;
        Actor a = f.actor;
        var r = f.rnd;
        f.finalYaw = env.scenicYaw(r);
        f.music = Sfx.music(env);
        f.musicAt = 9;

        // the rift stands behind the spot where play begins, so the actor walks out of it toward the view. Its way out
        // (the stumble, the turn, the reach) is walked three times: of the places that fit, one where that ground is
        // level wins, so nobody stumbles down a block out of it; then one whose whole way to the spot is level too; then
        // the earlier (near, the direction the view wanted). Where nothing near is level, a level place a little
        // farther, off to a side (the closing wide shot stands behind the spot: the actor must not start at its lens),
        // and they walk to the spot at the end; where there is none either, the least uneven
        Vec3 riftAt = null;
        float exitYaw = f.finalYaw;
        double best = Double.MAX_VALUE;
        int tried = 0;
        for (double back : new double[]{2.6, 2.2, 3.0, 4.0, 5.0})
            for (int i = 0; i < 12; i++, tried++) {
                int turn = i == 0 ? 0 : (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 30;
                if (back > 3 && Math.abs(turn) < 60) continue;
                float y = f.finalYaw + turn;
                Vec3 p = Env.dir(y).scale(-back);
                if (!env.walkable(p, Vec3.ZERO) || !env.level(p.add(Env.dir(y + 90).scale(-0.8)), p.add(Env.dir(y + 90).scale(0.8)), 0.1)
                        || !roomAbove(env, p)) continue;
                double score = exitUneven(env, p, y) * 10 + uneven(env, p) + tried * 1e-4;
                if (score < best) { best = score; riftAt = p; exitYaw = y; }
            }
        if (riftAt == null) throw new Scene.Unfit("no room for the rift");
        com.mojang.logging.LogUtils.getLogger().info("[cinematic_beginning] rift: {} blocks out, its way out is {} blocks off level, the way to the spot {}",
                String.format(java.util.Locale.ROOT, "%.1f", riftAt.horizontalDistance()), String.format(java.util.Locale.ROOT, "%.2f", exitUneven(env, riftAt, exitYaw)),
                String.format(java.util.Locale.ROOT, "%.2f", uneven(env, riftAt)));
        Vec3 base = new Vec3(riftAt.x, env.groundRel(riftAt), riftAt.z);
        var colour = cinematicarrival.client.Config.PORTAL_COLOR.get();
        int palette = colour == cinematicarrival.client.Config.PortalColor.RANDOM ? r.nextInt(cinematicarrival.client.render.Rift.PALETTE_COUNT) : colour.ordinal();
        Rift rift = new Rift(env, base, exitYaw, palette);
        f.props.add(rift);

        f.black.set(1);
        f.black.to(0.3f, 1.6f, 0, Ease.IN_OUT);
        // the actor waits inside the rift, invisible
        a.start(P.X, (float) riftAt.x).start(P.Z, (float) riftAt.z).start(P.YAW, exitYaw).start(P.ALPHA, 0).start(P.GAIT, 0.65f);

        // ---- the tear: a seam, then the oval, a breath of light
        float t = 1.6f;
        f.sound(t, SoundEvents.AMETHYST_BLOCK_RESONATE, base.add(0, 1.2, 0), 0.9f, 0.5f);
        f.sound(t + 0.4f, SoundEvents.RESPAWN_ANCHOR_CHARGE, base.add(0, 1.2, 0), 0.7f, 0.6f);
        rift.open.to(t, 0.9f, 0.16f, Ease.OUT);
        rift.open.to(t + 1.1f, 1.5f, 1, Ease.OUT_BACK);
        for (float s = t + 1.5f; s < 14; s += 2.2f) f.sound(s, SoundEvents.BEACON_AMBIENT, base.add(0, 1.2, 0), 0.5f, 1.5f);
        Vec3 riftMid = base.add(0, 1.25, 0);
        boolean side = r.nextBoolean();
        Vec3 wide = Cams.around(env, riftMid, exitYaw + (side ? 40 : -40), Cams.shuffled(r, 0, 15, -15, 30), 5.5, 0.2);
        f.shot(0, 4.4f).from(wide).to(wide.add(riftMid.subtract(wide).scale(0.25))).look(riftMid).fov(50, 46).shake(0.3f);

        // ---- out they come: a stumble, arms out, two quick steps, balance
        t = 4.2f;
        f.sound(t, SoundEvents.CHORUS_FRUIT_TELEPORT, riftMid, 0.6f, 0.7f);
        a.to(t, 0.25f, Ease.OUT, P.ALPHA, 1);
        a.startPose(Pose.STAND);
        a.to(t, 0.4f, Ease.OUT, P.LEAN, 15, P.RA_X, -48, P.LA_X, -32, P.RA_Z, 24, P.LA_Z, 32, P.HEAD_P, 10, P.SHRUG, 1);
        Vec3 stumble = riftAt.add(Env.dir(exitYaw).scale(OUT));
        a.to(t, 1.3f, Ease.WALK, P.X, (float) stumble.x, P.Z, (float) stumble.z);
        a.to(t + 0.35f, 0.4f, Ease.IN_OUT, P.ROLL, 5, P.LA_Z, 40, P.RA_Z, 16);
        a.to(t + 0.75f, 0.4f, Ease.IN_OUT, P.ROLL, -3, P.LA_Z, 18, P.RA_Z, 32);
        a.to(t + 1.15f, 0.85f, Ease.IN_OUT, P.ROLL, 0, P.LEAN, 2, P.RA_X, -6, P.LA_X, -4, P.RA_Z, 6, P.LA_Z, 8, P.HEAD_P, 3, P.SHRUG, 0, P.GAIT, 1);
        a.to(t, 2.2f, Ease.IN_OUT, P.BREATH, 2.2f);
        f.rustle(t + 0.1f, 1);
        // Footsteps come from travelled distance in Film.tick, the same phase as the legs.
        Vec3 exitCam = Cams.around(env, stumble.add(0, 1.2, 0), exitYaw + (side ? 25 : -25), Cams.shuffled(r, 0, 15, -15), 3.6, 0.1);
        f.shot(t, t + 2.4f).blend(0.6f).from(exitCam).to(exitCam.add(0, -0.2, 0)).look(tt -> a.head(tt).subtract(env.anchor).add(0, -0.3, 0)).fov(52, 48).shake(0.6f);

        // ---- the rift begins to close; they turn and reach for it
        t += 2.2f;
        f.sound(t, SoundEvents.BEACON_DEACTIVATE, riftMid, 0.8f, 1.15f);
        rift.open.to(t + 0.4f, 2.6f, 0.0f, Ease.IN);
        rift.closedAt = t + 3.0f;
        float turned = Moves.turnInPlace(f, t, exitYaw + 180);
        a.look(t, 0.5f, riftMid);
        a.to(turned - 0.1f, 0.5f, Ease.OUT, P.HEAD_R, 0, P.SHRUG, 1.0f);
        Vec3 reachPos = riftAt.add(Env.dir(exitYaw).scale(OUT - 0.6));
        f.say(turned + 0.2f, "unknown", 3, false);
        a.to(turned, 1.2f, Ease.IN_OUT, P.X, (float) reachPos.x, P.Z, (float) reachPos.z);
        a.to(turned + 0.2f, 0.7f, Ease.OUT, P.RA_X, -95, P.RA_Y, 5, P.RA_Z, 0, P.LEAN, 10, P.BEND, 8);
        // from where they turn: they then walk away from the lens toward the rift, never back into it
        Vec3 over = Cams.shoulder(env, a.head(turned).subtract(env.anchor), exitYaw + 180, !side, 2.4, 1.3);
        f.shot(t + 0.1f, rift.closedAt + 0.4f).from(over).to(over.add(riftMid.subtract(over).scale(0.15))).look(riftMid).blend(0.6f).fov(50, 44).shake(0.4f);
        f.sound(rift.closedAt - 0.1f, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), riftMid, 0.7f, 1.3f);
        f.sound(rift.closedAt, SoundEvents.AMETHYST_CLUSTER_BREAK, riftMid, 0.6f, 1.6f);

        // ---- gone. A beat of silence, the hand drops
        t = rift.closedAt + 0.3f;
        a.to(t, 0.9f, Ease.IN_OUT, P.RA_X, -20, P.RA_Y, 0, P.LEAN, 0, P.BEND, 0, P.SHRUG, 0);
        a.to(t + 0.4f, 0.8f, Ease.IN_OUT, P.HEAD_P, 12, P.RA_X, 0);
        // round from over the shoulder to the face, on the same side (the blend swings round them), then a held look;
        // where that side is blocked (a hill behind the rift), the other side or a profile, before any view from above
        float sgn = side ? 1 : -1;
        float[] near = Cams.shuffled(r, 0, 15, -15);
        float[] faceOffsets = {near[0], near[1], near[2], 60 * sgn, 45 * sgn, 75 * sgn, -45 * sgn, -60 * sgn};
        Vec3 face = Cams.around(env, a.head(t).subtract(env.anchor), exitYaw + 180 - 30 * sgn, faceOffsets, 2.4, 0);
        f.shot(t, t + 2.6f).blend(1.5f).from(face).look(tt -> a.head(tt).subtract(env.anchor)).fov(42).shake(0.3f);
        t += 2.6f;

        // ---- hands, then turning back to the world
        float hands = Moves.lookAtHands(f, t);
        Vec3 handsAt = a.local(t + 1, 0, 0.95, 0.45);
        Vec3 front = Cams.around(env, handsAt, exitYaw + 180 + (side ? -35 : 35), 2.2, -0.15);
        f.shot(t, hands).from(front).look(handsAt.add(a.head(t).subtract(env.anchor)).scale(0.5)).blend(0.5f).fov(44, 40);
        t = hands;
        float readyToWalk = Moves.turnInPlace(f, t, a.yawTo(t, 0, 0));
        float back = a.walk(readyToWalk, 0, 0, 1.2f);
        float turnedBack = Moves.turnInPlace(f, back, f.finalYaw);
        float looked = Moves.lookAround(f, turnedBack, f.finalYaw, false);
        Vec3 wide2 = Cams.aroundSeeing(env, new Vec3(0, 1.4, 0), new Vec3(0, 1.4, 0).add(Env.dir(f.finalYaw).scale(6)), f.finalYaw + 180 + (side ? 30 : -30), Cams.shuffled(r, 0, 20, -20), 4.8, 1.6);
        f.shot(t, looked).from(wide2).to(Cams.rise(env, wide2, new Vec3(0, 1.2, 0), 0.8)).look(tt -> a.head(tt).subtract(env.anchor).add(0, -0.5, 0).add(Env.dir(f.finalYaw).scale(2.2)))
                .blend(1.0f).fov(54, 60).shake(0.3f);
        Moves.ending(f, looked, 1.4f);
        Sfx.ambience(f, 0.5f, f.duration);
    }
}
