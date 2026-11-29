package cinematicarrival.client.anim;

import java.util.function.DoubleUnaryOperator;

/** A terrain-following trajectory shared by the body and camera, independent of rendering frame rate. */
public final class GroundMotion {
    private static final int RATE = 120;
    private static final int RADIUS = 30; // a step eases over half a second, with anticipation and landing
    private final double[] heights;

    public GroundMotion(float duration, DoubleUnaryOperator groundAtTime) {
        int count = (int) Math.ceil(duration * RATE) + 2;
        double[] raw = new double[count + 2 * RADIUS];
        for (int i = 0; i < raw.length; i++)
            raw[i] = groundAtTime.applyAsDouble(Math.max(0, Math.min(duration, (i - RADIUS) / (double) RATE)));
        heights = new double[count];
        for (int i = 0; i < count; i++) {
            double sum = 0, weight = 0;
            for (int j = -RADIUS; j <= RADIUS; j++) {
                double w = 1 + Math.cos(Math.PI * j / (RADIUS + 1));
                sum += raw[i + RADIUS + j] * w;
                weight += w;
            }
            heights[i] = sum / weight;
        }
    }

    public double at(float time) {
        double pos = Math.max(0, Math.min(heights.length - 1.000001, time * RATE));
        int i = (int) pos;
        return heights[i] + (heights[i + 1] - heights[i]) * (pos - i);
    }
}
