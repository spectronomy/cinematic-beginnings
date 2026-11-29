package cinematicarrival.client.render;

import java.util.List;
import java.util.Locale;

/** Visible paper surfaces during two right-to-left page turns. No rendering state or frame history. */
public final class BookSequence {
    public enum Page {
        FOREST, VILLAGE, CAVE, COAST, HERO, WORLD;
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Left/right are the exposed stacks; back/front belong to the travelling sheet. */
    public record Frame(int atlas, Page left, Page right, Page back, Page front) {}

    public static final List<Frame> FRAMES = List.of(
            new Frame(0, Page.FOREST, Page.VILLAGE, Page.FOREST, Page.VILLAGE),
            new Frame(1, Page.FOREST, Page.COAST, Page.CAVE, Page.VILLAGE),
            new Frame(2, Page.CAVE, Page.COAST, Page.CAVE, Page.COAST),
            new Frame(3, Page.CAVE, Page.WORLD, Page.HERO, Page.COAST),
            new Frame(4, Page.HERO, Page.WORLD, Page.HERO, Page.WORLD));

    public static Frame at(float firstTurn, float secondTurn) {
        if (secondTurn >= 1) return FRAMES.get(4);
        if (secondTurn > 0) return FRAMES.get(3);
        if (firstTurn >= 1) return FRAMES.get(2);
        if (firstTurn > 0) return FRAMES.get(1);
        return FRAMES.get(0);
    }

    private BookSequence() {}
}
