package cinematicarrival.client;

import cinematicarrival.CinematicArrival;
import cinematicarrival.client.render.ActorRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

@Mod(value = CinematicArrival.ID, dist = Dist.CLIENT)
public final class CinematicArrivalClient {
    public CinematicArrivalClient(IEventBus modBus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(cinematicarrival.client.scene.Director::collectAddonScenes));
        mod.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory) (m, parent) -> ConfigScreen.create(parent));
        modBus.addListener(Theme::addPack); // a modpack's look: config/cinematic_beginning/theme
        modBus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) rm -> {
            ActorRenderer.reset();
            cinematicarrival.client.render.BookTextures.reset();
            cinematicarrival.client.scenes.NewChapter.reset();
            Theme.check();
        }));
    }
}
