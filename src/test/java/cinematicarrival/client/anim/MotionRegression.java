package cinematicarrival.client.anim;

/** Run by check: exercise actual trajectory code without launching a game or depending on frame timing. */
public final class MotionRegression {
    public static void main(String[] args) {
        GroundMotion flat = new GroundMotion(6, t -> 73.25);
        GroundMotion steps = new GroundMotion(6, t -> t < 2 ? 64 : t < 4 ? 65 : 64);
        double maxTickChange = 0;
        for (int i = 0; i <= 720; i++) {
            float t = i / 120f;
            require(Math.abs(flat.at(t) - 73.25) < 1e-9, "flat ground must remain still");
            require(steps.at(t) >= 64 - 1e-9 && steps.at(t) <= 65 + 1e-9, "no height overshoot");
            maxTickChange = Math.max(maxTickChange, Math.abs(steps.at(t + 0.05f) - steps.at(t)));
            if (t > 1.7 && t < 2.3) require(steps.at(t + 0.01f) >= steps.at(t) - 1e-9, "step up is monotone");
            if (t > 3.7 && t < 4.3) require(steps.at(t + 0.01f) <= steps.at(t) + 1e-9, "step down is monotone");
        }
        require(maxTickChange < 0.21, "one-block change must not become a one-frame drop");
        require(Math.abs(steps.at(0) - 64) < 1e-9 && Math.abs(steps.at(6) - 64) < 1e-9, "endpoints settle exactly");
        double reference = steps.at(2.07f);
        for (int fps : new int[]{20, 30, 60, 144}) {
            for (int i = 0; i < 5 * fps; i++) steps.at(i / (float) fps);
            require(steps.at(2.07f) == reference, "trajectory must not depend on render history");
        }
        for (int i = 0; i < 1000; i++) {
            float x = i / 1000f;
            require(Ease.WALK.apply(x + 0.001f) >= Ease.WALK.apply(x), "walking moves forward continuously");
            require(Ease.WALK.apply(x + 0.001f) - Ease.WALK.apply(x) < 0.0013f, "walking respects cruise speed");
        }
        System.out.println("Motion regression passed; maximum 50ms height change: " + maxTickChange);
    }

    private static void require(boolean condition, String why) {
        if (!condition) throw new AssertionError(why);
    }
}
