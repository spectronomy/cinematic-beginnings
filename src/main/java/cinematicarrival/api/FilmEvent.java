package cinematicarrival.api;

import net.neoforged.bus.api.Event;

/**
 * Addon API: a film began or ended, posted on NeoForge.EVENT_BUS on the client. For mods that should step aside
 * while a film plays (their own HUD, sounds, input). See docs/ADDONS.md.
 */
public abstract class FilmEvent extends Event {
    private final String scene;

    protected FilmEvent(String scene) { this.scene = scene; }

    /** The id of the scene that plays (or played). */
    public String scene() { return scene; }

    /** The film starts now: the camera, HUD and input are the film's until End. */
    public static final class Start extends FilmEvent {
        public Start(String scene) { super(scene); }
    }

    /** The film is over and the player has the game back; skipped: it did not play to its end. */
    public static final class End extends FilmEvent {
        private final boolean skipped;

        public End(String scene, boolean skipped) {
            super(scene);
            this.skipped = skipped;
        }

        public boolean skipped() { return skipped; }
    }
}
