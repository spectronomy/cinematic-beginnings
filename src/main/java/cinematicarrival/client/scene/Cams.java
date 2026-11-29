package cinematicarrival.client.scene;

import net.minecraft.world.phys.Vec3;

/**
 * Camera placement that respects the terrain. Every candidate is tested: room around the lens, a clear view of
 * the subject (head and body), and an uncluttered foreground; the best one wins, earlier offsets are preferred.
 */
public final class Cams {
    /**
     * A camera around a focus: yaw is the world direction from the focus to the camera, offsets are tried around it
     * (earlier = preferred), at the given distance or a bit closer. Never inside a block.
     */
    public static Vec3 around(Env env, Vec3 focus, float yaw, float[] offsets, double dist, double height) {
        Vec3 best = null;
        double bestScore = -1e9;
        double[] scales = {1, 0.82, 0.66, 1, 1};
        double[] lift = {0, 0, 0, 1.3, 2.6}; // nowhere at the wanted height: look from higher up
        for (int si = 0; si < scales.length; si++) {
            if (si >= 3 && best != null && bestScore >= 3) break; // higher up only if nothing decent lower
            double d = dist * scales[si];
            for (int oi = 0; oi < offsets.length; oi++) {
                Vec3 p = focus.add(Env.dir(yaw + offsets[oi]).scale(d)).add(0, height * scales[si] + lift[si], 0);
                double s = score(env, p, focus);
                if (s < 0) continue;
                s -= oi * 0.6 + si * 1.5;
                if (s > bestScore) { bestScore = s; best = p; }
            }
            if (best != null && bestScore > 4) break; // good enough at this distance
        }
        return best != null ? best : focus.add(0, 2.5, 0).add(Env.dir(yaw).scale(Math.max(1.5, dist * 0.6)));
    }

    public static Vec3 around(Env env, Vec3 focus, float yaw, double dist, double height) {
        return around(env, focus, yaw, new float[]{0, 15, -15, 30, -30, 50, -50, 75, -75}, dist, height);
    }

    /** Like around, but the shot also looks past the subject at lookAt: both must be in clear view, foreground included. */
    public static Vec3 aroundSeeing(Env env, Vec3 subject, Vec3 lookAt, float yaw, float[] offsets, double dist, double height) {
        Vec3 best = null;
        double bestScore = -1e9;
        for (double sc : new double[]{1, 0.8, 1.25}) for (double lift : new double[]{0, 0.8, 1.6}) for (int oi = 0; oi < offsets.length; oi++) {
            Vec3 p = subject.add(Env.dir(yaw + offsets[oi]).scale(dist * sc)).add(0, height + lift, 0);
            double a = score(env, p, subject), b = score(env, p, lookAt);
            if (a < 0 || b < 0) continue;
            double s = a + b - oi * 0.5 - lift * 1.2 - Math.abs(sc - 1) * 2;
            if (s > bestScore) { bestScore = s; best = p; }
        }
        return best != null ? best : around(env, subject, yaw, offsets, dist, height);
    }

    /** -1: unusable. Otherwise higher is better: a free lens, the subject fully visible, little in the foreground. */
    public static double score(Env env, Vec3 cam, Vec3 focus) {
        if (!env.cameraSpot(cam, focus)) return -1;
        // room around the lens, so the near plane never cuts into a block
        for (int i = 0; i < 6; i++) {
            Vec3 o = cam.add(i == 0 ? 0.3 : i == 1 ? -0.3 : 0, i == 2 ? 0.3 : i == 3 ? -0.3 : 0, i == 4 ? 0.3 : i == 5 ? -0.3 : 0);
            if (!env.cameraSpot(o, focus) && !env.clear(cam, o)) return -1;
        }
        // never inside the hero, who spends most of the film on the spot where the player appears
        if (Math.hypot(cam.x, cam.z) < 0.9 && cam.y > -0.2 && cam.y < 2.2) return -1;
        double s = 6;
        if (!env.clear(cam, focus.add(0, -0.75, 0))) s -= 3; // the body hidden behind a ledge
        // foreground clutter: rays around the line of sight
        Vec3 d = focus.subtract(cam);
        double len = Math.min(d.length(), 5);
        Vec3 dir = d.normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
        for (int i = -1; i <= 1; i += 2)
            for (int j = -1; j <= 1; j += 2) {
                Vec3 ray = dir.add(side.scale(i * 0.35)).add(0, j * 0.2, 0).normalize().scale(len);
                if (!env.clear(cam, cam.add(ray))) s -= 1.5;
            }
        return s;
    }

    /** Over a shoulder of someone facing yaw: behind and well to the side, so the subject sits off-centre. */
    public static Vec3 shoulder(Env env, Vec3 head, float facingYaw, boolean right, double back) {
        return shoulder(env, head, facingYaw, right, back, 0.9);
    }

    /** The same, never nearer than near: within about a block the head fades out (ClientEvents) and reads as a ghost. */
    public static Vec3 shoulder(Env env, Vec3 head, float facingYaw, boolean right, double back, double near) {
        Vec3 f = Env.dir(facingYaw);
        Vec3 side = new Vec3(-f.z, 0, f.x).scale(right ? 0.85 : -0.85);
        Vec3 best = null;
        double bestScore = -1e9;
        for (double b = back; b >= near; b -= 0.35) {
            for (double up : new double[]{0.25, 0.5, 1.0}) for (int sd = 1; sd >= -1; sd -= 2) {
                Vec3 p = head.subtract(f.scale(b)).add(side.scale(sd)).add(0, up, 0);
                double s = score(env, p, head);
                if (s < 0) continue;
                s += b - (sd < 0 ? 1.5 : 0) - up; // farther is calmer; the asked-for side, low, preferred
                if (s > bestScore) { bestScore = s; best = p; }
            }
        }
        return best != null ? best : around(env, head, facingYaw + 180 + (right ? 25 : -25), back + 0.6, 0.8);
    }

    /** A crane up from cam by at most up: only as high as stays out of leaves and keeps the hero (at focus) in view. */
    public static Vec3 rise(Env env, Vec3 cam, Vec3 focus, double up) {
        for (double k = up; k > 0.05; k -= up / 3) {
            Vec3 p = cam.add(0, k, 0);
            if (env.clear(cam, p) && score(env, p, focus) >= 2) return p;
        }
        return cam;
    }

    /** Shuffled copy of the offsets with the first n kept in front (preferred angles). */
    public static float[] shuffled(java.util.Random r, float... offsets) {
        float[] o = offsets.clone();
        for (int i = o.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            float tmp = o[i]; o[i] = o[j]; o[j] = tmp;
        }
        return o;
    }

    private Cams() {}
}
