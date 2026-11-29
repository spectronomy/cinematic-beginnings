package cinematicarrival;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

/** Common entry point: the server decides when a player arrives for the first time and keeps them safe while the film plays. */
@Mod(CinematicArrival.ID)
public final class CinematicArrival {
    public static final String ID = "cinematic_beginning";
    /** The built-in scenes' ids, for the server side (the scenes are client classes: keep in step with Director.SCENES); addons add more. */
    public static final List<String> SCENES = List.of("newchapter", "intotheunknown");

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    /** Set once the player has had (or skipped) their arrival in this world; survives death, so it never replays. */
    public static final Supplier<AttachmentType<Boolean>> ARRIVED = ATTACHMENTS.register("arrived",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    public CinematicArrival(IEventBus modBus, ModContainer mod) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(Network::register);
        mod.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, ServerConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
