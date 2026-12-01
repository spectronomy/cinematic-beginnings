package cinematicarrival.api;

import cinematicarrival.client.scene.Scene;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Addon API: fired once while the client finishes loading. Register your scenes here; a scene with the id of a
 * built-in one ("newchapter", "intotheunknown") replaces it. Client only. NeoForge and Forge: on every mod's event
 * bus. Fabric: {@code RegisterScenesEvent.EVENT.register(e -> ...)} from your client entrypoint. See docs/ADDONS.md.
 */
public final class RegisterScenesEvent
        //? if neoforge {
        extends net.neoforged.bus.api.Event implements net.neoforged.fml.event.IModBusEvent
        //?} elif forge {
        /*extends net.minecraftforge.eventbus.api.Event implements net.minecraftforge.fml.event.IModBusEvent
        *///?}
{
    //? if fabric {
    /*public static final net.fabricmc.fabric.api.event.Event<Consumer<RegisterScenesEvent>> EVENT = FilmEvent.event();
    *///?}

    private final Map<String, Scene> scenes;

    /** Fired by the mod; addons only receive it. */
    public RegisterScenesEvent(Map<String, Scene> scenes) { this.scenes = scenes; }

    /** Adds a scene, or replaces the one that has the same id. */
    public void register(Scene scene) { scenes.put(scene.id(), scene); }

    /** Fired by the mod (Director): asks every addon for its scenes. */
    public static void post(Map<String, Scene> scenes) {
        RegisterScenesEvent e = new RegisterScenesEvent(scenes);
        //? if fabric {
        /*EVENT.invoker().accept(e);
        *///?} elif forge {
        /*net.minecraftforge.fml.ModLoader.get().postEvent(e);
        *///?} else {
        net.neoforged.fml.ModLoader.postEvent(e);
        //?}
    }
}
