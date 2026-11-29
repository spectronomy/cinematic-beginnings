package cinematicarrival.api;

import cinematicarrival.client.scene.Scene;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.Map;

/**
 * Addon API: fired once on every mod's event bus while the client finishes loading. Register your scenes here; a
 * scene with the id of a built-in one ("newchapter", "intotheunknown") replaces it. Client only. See docs/ADDONS.md.
 */
public final class RegisterScenesEvent extends Event implements IModBusEvent {
    private final Map<String, Scene> scenes;

    /** Fired by the mod; addons only receive it. */
    public RegisterScenesEvent(Map<String, Scene> scenes) { this.scenes = scenes; }

    /** Adds a scene, or replaces the one that has the same id. */
    public void register(Scene scene) { scenes.put(scene.id(), scene); }
}
