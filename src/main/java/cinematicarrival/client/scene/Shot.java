package cinematicarrival.client.scene;

import cinematicarrival.client.anim.Ease;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One camera setup between t0 and the next shot. Position and target each travel from a start to an end point;
 * either may follow something moving (functions of time). A shot either cuts in or blends from the previous one.
 */
public final class Shot {
    /** Anchor-relative point that may move with time. */
    public interface Fn { Vec3 at(float t); }

    public record Cam(Vec3 pos, float yaw, float pitch, float roll, float fov) {
        Cam lerp(Cam o, float k) {
            return new Cam(pos.lerp(o.pos, k), yaw + Mth.wrapDegrees(o.yaw - yaw) * k, Mth.lerp(k, pitch, o.pitch),
                    Mth.lerp(k, roll, o.roll), Mth.lerp(k, fov, o.fov));
        }
    }

    final float t0, t1;
    Fn from, to, lookFrom, lookTo;
    Ease move = Ease.IN_OUT;
    float blend;
    /** Which way round the hero the blend into this shot swings (Film.swing): 0 until it first does. */
    int swingWay;
    Ease blendEase = Ease.IN_OUT;
    float fov0 = 55, fov1 = 55, roll0, roll1, shake = 0.35f;

    public Shot(float t0, float t1) { this.t0 = t0; this.t1 = t1; }

    public static Fn at(Vec3 v) { return t -> v; }

    public Shot from(Vec3 p) { return from(at(p)); }
    public Shot from(Fn p) { from = p; if (to == null) to = p; return this; }
    public Shot to(Vec3 p) { return to(at(p)); }
    public Shot to(Fn p) { to = p; return this; }
    public Shot look(Vec3 p) { return look(at(p)); }
    public Shot look(Fn p) { lookFrom = lookTo = p; return this; }
    public Shot lookTo(Vec3 p) { return lookTo(at(p)); }
    public Shot lookTo(Fn p) { lookTo = p; return this; }
    public Shot move(Ease e) { move = e; return this; }
    /** Blend in from the previous shot over this many seconds instead of cutting. */
    public Shot blend(float s) { blend = s; return this; }
    public Shot blend(float s, Ease e) { blend = s; blendEase = e; return this; }
    public Shot fov(float f) { fov0 = fov1 = f; return this; }
    public Shot fov(float a, float b) { fov0 = a; fov1 = b; return this; }
    public Shot roll(float a, float b) { roll0 = a; roll1 = b; return this; }
    public Shot shake(float s) { shake = s; return this; }

    Cam eval(float t, float seed) {
        float u = move.apply(Mth.clamp((t - t0) / Math.max(0.01f, t1 - t0), 0, 1));
        Vec3 pos = from.at(t).lerp(to.at(t), u);
        Vec3 look = lookFrom.at(t).lerp(lookTo.at(t), u);
        Vec3 d = look.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        // handheld drift: slow, layered, never jittery
        float s = cinematicarrival.client.Config.CALM.get() ? 0 : shake; // calm camera: no handheld drift
        yaw += (Mth.sin(t * 0.71f + seed) * 0.6f + Mth.sin(t * 1.37f + seed * 2) * 0.25f) * s;
        pitch += (Mth.sin(t * 0.53f + seed * 3) * 0.45f + Mth.sin(t * 1.61f + seed) * 0.2f) * s;
        float roll = Mth.lerp(u, roll0, roll1) + Mth.sin(t * 0.43f + seed * 5) * 0.3f * s;
        return new Cam(pos, yaw, pitch, roll, Mth.lerp(u, fov0, fov1));
    }
}
