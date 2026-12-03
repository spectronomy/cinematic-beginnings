package cinematicarrival;

//? if >=1.21 {
import net.neoforged.neoforge.common.ModConfigSpec;
//?} else
/*import net.minecraftforge.common.ModConfigSpec;*/

import java.nio.file.Path;

/** The few things each mod loader does its own way; everything else in the mod is plain Minecraft. */
public final class Platform {
    public static boolean isLoaded(String mod) {
        //? if fabric {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(mod);
        *///?} elif forge {
        /*return net.minecraftforge.fml.ModList.get().isLoaded(mod);
        *///?} else {
        return net.neoforged.fml.ModList.get().isLoaded(mod);
        //?}
    }

    public static Path configDir() {
        //? if fabric {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        *///?} elif forge {
        /*return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();
        *///?} else {
        return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
        //?}
    }

    public static boolean isClient() {
        //? if fabric {
        /*return net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT;
        *///?} elif forge {
        /*return net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient();
        *///?} else {
        return net.neoforged.fml.loading.FMLEnvironment.dist.isClient();
        //?}
    }

    /** A NeoForge-style config (on Fabric through Forge Config API Port); client: the CLIENT type, else SERVER. */
    public static void registerConfig(boolean client, ModConfigSpec spec) {
        //? if fabric && >=1.21.11 {
        /*fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry.INSTANCE.register(CinematicArrival.ID,
                client ? net.neoforged.fml.config.ModConfig.Type.CLIENT : net.neoforged.fml.config.ModConfig.Type.SERVER, spec);
        *///?} elif fabric && >=1.21 {
        /*fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry.INSTANCE.register(CinematicArrival.ID,
                client ? net.neoforged.fml.config.ModConfig.Type.CLIENT : net.neoforged.fml.config.ModConfig.Type.SERVER, spec);
        *///?} elif fabric {
        /*fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry.INSTANCE.register(CinematicArrival.ID,
                client ? net.minecraftforge.fml.config.ModConfig.Type.CLIENT : net.minecraftforge.fml.config.ModConfig.Type.SERVER, spec);
        *///?} elif forge {
        /*net.minecraftforge.fml.ModLoadingContext.get().registerConfig(
                client ? net.minecraftforge.fml.config.ModConfig.Type.CLIENT : net.minecraftforge.fml.config.ModConfig.Type.SERVER, spec);
        *///?} else {
        net.neoforged.fml.ModLoadingContext.get().getActiveContainer().registerConfig(
                client ? net.neoforged.fml.config.ModConfig.Type.CLIENT : net.neoforged.fml.config.ModConfig.Type.SERVER, spec);
        //?}
    }

    private Platform() {}
}
