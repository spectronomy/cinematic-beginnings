package cinematicarrival.client.anim;

/** Easing curves. Expressive ones (BACK, SETTLE) give poses a small overshoot so they land with weight. */
public enum Ease {
    LINEAR, IN, OUT, IN_OUT, WALK, OUT_BACK, IN_OUT_BACK, SETTLE, STEP;

    public float apply(float x) {
        if (x <= 0) return 0;
        if (x >= 1) return 1;
        return switch (this) {
            case LINEAR -> x;
            case IN -> x * x * x;
            case OUT -> 1 - (1 - x) * (1 - x) * (1 - x);
            case IN_OUT -> 0.5f - 0.5f * (float) Math.cos(Math.PI * x); // gentle: no sudden burst in the middle
            // Integrated velocity: accelerate for 20%, cruise, then decelerate for 20%.
            case WALK -> x < 0.2f ? x * x / 0.32f : x > 0.8f ? 1 - (1 - x) * (1 - x) / 0.32f : (x - 0.1f) / 0.8f;
            case OUT_BACK -> { float c = 1.4f; float y = x - 1; yield 1 + (c + 1) * y * y * y + c * y * y; }
            case IN_OUT_BACK -> {
                float c = 1.2f * 1.525f;
                yield x < 0.5f ? (float) (Math.pow(2 * x, 2) * ((c + 1) * 2 * x - c)) / 2
                        : (float) (Math.pow(2 * x - 2, 2) * ((c + 1) * (x * 2 - 2) + c) + 2) / 2;
            }
            // damped spring: arrives fast, overshoots a little, rests
            case SETTLE -> 1 - (float) (Math.exp(-6 * x) * Math.cos(9 * x)) * (1 - x);
            case STEP -> 0;
        };
    }
}
