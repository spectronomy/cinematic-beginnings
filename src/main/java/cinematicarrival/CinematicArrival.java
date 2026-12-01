package cinematicarrival;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Common entry point: the server decides when a player arrives for the first time and keeps them safe while the film plays. */
//? if fabric {
/*public final class CinematicArrival implements net.fabricmc.api.ModInitializer {
    @Override public void onInitialize() { init(); }
*///?} elif forge {
/*@net.minecraftforge.fml.common.Mod(CinematicArrival.ID)
public final class CinematicArrival {
    public CinematicArrival() {
        init();
        if (Platform.isClient()) cinematicarrival.client.CinematicArrivalClient.init();
    }
*///?} else {
@net.neoforged.fml.common.Mod(CinematicArrival.ID)
public final class CinematicArrival {
    public CinematicArrival() { init(); }
//?}

    public static final String ID = "cinematic_beginning";
    /** The built-in scenes' ids, for the server side (the scenes are client classes: keep in step with Director.SCENES); addons add more. */
    public static final List<String> SCENES = List.of("newchapter", "intotheunknown");

    private static void init() {
        Network.register();
        Platform.registerConfig(false, ServerConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
