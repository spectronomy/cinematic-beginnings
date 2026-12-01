package cinematicarrival.api;

import java.util.function.Consumer;

/**
 * Addon API: a film began or ended, on the client. For mods that should step aside while a film plays (their own
 * HUD, sounds, input). NeoForge: on NeoForge.EVENT_BUS; Forge: on MinecraftForge.EVENT_BUS; Fabric: the events
 * {@code FilmEvent.START} and {@code FilmEvent.END}. See docs/ADDONS.md.
 */
public abstract class FilmEvent
        //? if neoforge {
        extends net.neoforged.bus.api.Event
        //?} elif forge {
        /*extends net.minecraftforge.eventbus.api.Event
        *///?}
{
    //? if fabric {
    /*public static final net.fabricmc.fabric.api.event.Event<Consumer<Start>> START = event();
    public static final net.fabricmc.fabric.api.event.Event<Consumer<End>> END = event();

    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T> net.fabricmc.fabric.api.event.Event<Consumer<T>> event() {
        return net.fabricmc.fabric.api.event.EventFactory.createArrayBacked((Class) Consumer.class,
                listeners -> (Consumer<T>) e -> { for (Object l : (Object[]) listeners) ((Consumer<T>) l).accept(e); });
    }
    *///?}

    /** Fired by the mod (FilmManager). */
    public static void post(FilmEvent e) {
        //? if fabric {
        /*if (e instanceof Start s) START.invoker().accept(s);
        else END.invoker().accept((End) e);
        *///?} elif forge {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e);
        *///?} else {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(e);
        //?}
    }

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
