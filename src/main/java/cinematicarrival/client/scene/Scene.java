package cinematicarrival.client.scene;

/** An intro. Suitability says how well it fits a place (0 = cannot play here); build fills a film or throws Unfit. */
public interface Scene {
    String id();

    int suitability(Env env);

    void build(Film f);

    /** The place turned out unsuitable while building (no room to walk, no shore...). Another scene is tried. */
    final class Unfit extends RuntimeException {
        public Unfit(String why) { super(why, null, false, false); }
    }
}
