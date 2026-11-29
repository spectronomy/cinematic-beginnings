package cinematicarrival.api;

import cinematicarrival.client.anim.Ease;
import cinematicarrival.client.anim.P;
import cinematicarrival.client.scene.Cams;
import cinematicarrival.client.scene.Env;
import cinematicarrival.client.scene.Film;
import cinematicarrival.client.scene.Moves;
import cinematicarrival.client.scene.Scene;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * The example scene of docs/ADDONS.md, compiled with every build so the guide cannot fall behind the code. Not part
 * of the mod; an addon registers its scenes the way {@link #register} shows.
 */
public final class ExampleAddonScene implements Scene {
    @Override
    public String id() { return "examplemod_sunrise"; } // prefixed with the addon's mod id, no colon

    /** How well it fits this place: 0 never; the built-in scenes say 3 (the director weighs fit x fit). */
    @Override
    public int suitability(Env env) { return 2; }

    @Override
    public void build(Film f) {
        Env env = f.env;
        var a = f.actor;
        f.finalYaw = env.scenicYaw(f.rnd); // where the player looks when the film hands over
        a.start(P.YAW, f.finalYaw);
        f.black.set(1);
        f.black.to(0.2f, 1.5f, 0, Ease.IN_OUT); // fade in from black

        Vec3 head = a.head(0).subtract(env.anchor); // film positions are relative to env.anchor
        Vec3 front = Cams.around(env, head, f.finalYaw, 3.0, 0.2); // in front of the hero, clear of blocks
        f.shot(0, 6).from(front).to(front.add(0, 0.3, 0)).look(head).fov(50, 44).shake(0.3f);

        f.sound(0.5f, SoundEvents.AMETHYST_BLOCK_CHIME, head, 0.6f, 1.2f);
        f.say(1.5f, "examplemod.line.sunrise", 2, false); // examplemod.line.sunrise.0 and .1 in the addon's lang files
        a.to(1.0f, 0.8f, Ease.IN_OUT, P.HEAD_P, -10); // looks up a little
        float looked = Moves.lookAround(f, 2.5f, f.finalYaw, false);
        Moves.ending(f, looked, 1.2f); // the camera flies into the player's eyes; the film ends when it lands
    }

    /** In the addon's client entry point: modBus.addListener(ExampleAddonScene::register). */
    public static void register(RegisterScenesEvent e) { e.register(new ExampleAddonScene()); }
}
