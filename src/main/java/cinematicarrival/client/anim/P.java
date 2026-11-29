package cinematicarrival.client.anim;

/**
 * Actor channels. Angles are degrees. Arm/leg Z and Y are mirrored for the left side, so a positive value means
 * the same thing on both sides (Z+ = away from the body, Y+ = turned outward).
 */
public enum P {
    /** Hips, blocks relative to the scene anchor; Y is height above the ground under the hips when GROUND = 1. */
    X(0), Y(0.70f), Z(0), GROUND(1),
    /** World yaw the hips face; LEAN tips the whole body forward around the hips, ROLL sideways. */
    YAW(0), LEAN(0), ROLL(0),
    /** Waist bend (legs stay where they are) and chest twist relative to the hips. */
    BEND(0), TWIST(0),
    HEAD_P(0), HEAD_Y(0), HEAD_R(0),
    RA_X(0), RA_Y(0), RA_Z(0), LA_X(0), LA_Y(0), LA_Z(0),
    RL_X(0), RL_Y(0), RL_Z(0), LL_X(0), LL_Y(0), LL_Z(0),
    /** Independent foot lift in blocks, for stepping and turning with rigid vanilla legs. */
    RF_LIFT(0), LF_LIFT(0),
    /** Shoulders raised, pixels. */
    SHRUG(0),
    /** Walk cycle strength (it also scales with speed), look-at weight, eyelids closed, breathing depth, opacity. */
    GAIT(1), LOOK(0), EYES(0), BREATH(1), ALPHA(1),
    /** Look-at target, anchor relative. */
    LX(0), LY(1.6f), LZ(0),
    /**
     * Planted feet: with PLANT = 1 the feet stay at (FX, FY, FZ) (anchor relative, FY a height, not ground-following)
     * and the hips go wherever the legs' angles put them, so sitting, rising and crouching never slide or float.
     */
    FX(0), FY(0), FZ(0), PLANT(0);

    public final float def;

    P(float def) { this.def = def; }
}
