package cinematicarrival.client.anim;

import java.util.ArrayList;
import java.util.List;

/**
 * One animated value. Each segment eases from wherever the value is at its start (even mid-way through an
 * earlier segment) to its target, so overlapping keys blend instead of jumping.
 */
public final class Track {
    private record Seg(float t0, float t1, float to, Ease ease) {}

    private final List<Seg> segs = new ArrayList<>();
    private float[] starts = new float[0];
    private float base;
    private boolean dirty;

    public Track(float base) { this.base = base; }

    public void set(float value) { base = value; dirty = true; }

    public void to(float t, float dur, float value, Ease ease) {
        Seg s = new Seg(t, t + Math.max(dur, 1e-4f), value, ease);
        int i = segs.size();
        while (i > 0 && segs.get(i - 1).t0 > t) i--; // keep sorted by start, stable for equal starts
        segs.add(i, s);
        dirty = true;
    }

    public float at(float t) {
        if (dirty) bake();
        float v = base;
        for (int i = 0; i < segs.size(); i++) {
            Seg s = segs.get(i);
            if (t < s.t0) break;
            v = t >= s.t1 ? s.to : starts[i] + (s.to - starts[i]) * s.ease.apply((t - s.t0) / (s.t1 - s.t0));
        }
        return v;
    }

    /** Value at the end of all keys. */
    public float last() { return segs.isEmpty() ? base : at(segs.get(segs.size() - 1).t1 + 1); }

    private void bake() {
        dirty = false;
        starts = new float[segs.size()];
        for (int i = 0; i < segs.size(); i++) starts[i] = evalBefore(i, segs.get(i).t0);
    }

    private float evalBefore(int n, float t) {
        float v = base;
        for (int i = 0; i < n; i++) {
            Seg s = segs.get(i);
            if (t < s.t0) break;
            v = t >= s.t1 ? s.to : starts[i] + (s.to - starts[i]) * s.ease.apply((t - s.t0) / (s.t1 - s.t0));
        }
        return v;
    }
}
