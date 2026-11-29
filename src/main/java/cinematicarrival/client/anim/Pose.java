package cinematicarrival.client.anim;

import java.util.EnumMap;
import java.util.Map;

/** A named set of channel values; anything not listed is left as it is. */
public final class Pose {
    final Map<P, Float> values = new EnumMap<>(P.class);

    public static Pose of(Object... pv) {
        Pose p = new Pose();
        for (int i = 0; i < pv.length; i += 2) p.values.put((P) pv[i], ((Number) pv[i + 1]).floatValue());
        return p;
    }

    /** Relaxed standing: every limb back to neutral. */
    public static final Pose STAND = of(P.Y, Actor.STAND, P.LEAN, 0, P.ROLL, 0, P.BEND, 0, P.TWIST, 0, P.HEAD_P, 0, P.HEAD_Y, 0, P.HEAD_R, 0,
            P.RA_X, 0, P.RA_Y, 0, P.RA_Z, 0, P.LA_X, 0, P.LA_Y, 0, P.LA_Z, 0,
            P.RL_X, 0, P.RL_Y, 0, P.RL_Z, 0, P.LL_X, 0, P.LL_Y, 0, P.LL_Z, 0, P.SHRUG, 0);

    /** On the back, arms loose at the sides, head turned a little. */
    public static final Pose LIE_BACK = of(P.Y, Actor.LIE, P.LEAN, -90, P.BEND, 0, P.HEAD_P, -6, P.HEAD_Y, 18, P.HEAD_R, 0,
            P.RA_X, 8, P.RA_Z, 14, P.LA_X, 8, P.LA_Z, 9, P.RL_X, 0, P.RL_Z, 4, P.LL_X, 0, P.LL_Z, 7, P.RL_Y, 6, P.LL_Y, 10); // arms resting on the ground

    /** Sitting on the ground, legs forward, leaning back on both hands. */
    public static final Pose SIT_BACK = of(P.Y, Actor.SIT, P.LEAN, -14, P.BEND, 0, P.HEAD_P, 6, P.HEAD_R, 0,
            P.RA_X, 32, P.RA_Z, 14, P.LA_X, 32, P.LA_Z, 14, P.RL_X, -76, P.RL_Y, 8, P.RL_Z, 3, P.LL_X, -80, P.LL_Y, 12, P.LL_Z, 5);

    /** Sitting, knees loosely apart, hands resting on the legs. */
    public static final Pose SIT_REST = of(P.Y, Actor.SIT, P.LEAN, 6, P.BEND, 0, P.HEAD_P, 8, P.HEAD_R, 0,
            P.RA_X, -38, P.RA_Y, -8, P.RA_Z, 6, P.LA_X, -36, P.LA_Y, -8, P.LA_Z, 6,
            P.RL_X, -86, P.RL_Y, 18, P.RL_Z, 2, P.LL_X, -86, P.LL_Y, 18, P.LL_Z, 2);

    private Pose() {}
}
