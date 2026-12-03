package cinematicarrival.client;

import cinematicarrival.CinematicArrival;
import cinematicarrival.Platform;
import cinematicarrival.client.render.ActorRenderer;
import cinematicarrival.client.scene.Director;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Client entry point: the client settings, the settings screen, resource reloads and the film's world rendering, per loader. */
//? if fabric {
/*public final class CinematicArrivalClient implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient() {
        Platform.registerConfig(true, Config.SPEC);
        receive();
        // after every mod's client entrypoint, so addons have registered their scenes
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Director.collectAddonScenes());
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES).registerReloadListener(
                new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener() {
                    @Override public net.minecraft.resources.ResourceLocation getFabricId() { return CinematicArrival.id("film"); }
                    @Override public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager rm) { reloaded(); }
                });
        rendering();
    }
*///?} elif forge {
/*public final class CinematicArrivalClient {
    // while the mod is constructed (CinematicArrival)
    public static void init() {
        Platform.registerConfig(true, Config.SPEC);
        net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> ConfigScreen.create(parent)));
        var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(Director::collectAddonScenes));
        modBus.addListener((net.minecraftforge.client.event.RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((ResourceManagerReloadListener) rm -> reloaded()));
        rendering();
    }
*///?} else {
@net.neoforged.fml.common.Mod(value = CinematicArrival.ID, dist = net.neoforged.api.distmarker.Dist.CLIENT)
public final class CinematicArrivalClient {
    public CinematicArrivalClient(net.neoforged.bus.api.IEventBus modBus, net.neoforged.fml.ModContainer mod) {
        Platform.registerConfig(true, Config.SPEC);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(Director::collectAddonScenes));
        mod.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (net.neoforged.neoforge.client.gui.IConfigScreenFactory) (m, parent) -> ConfigScreen.create(parent));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) ->
                e.registerReloadListener((ResourceManagerReloadListener) rm -> reloaded()));
        rendering();
    }
//?}

    /** The hero and the props, drawn in the world right after its entities. */
    private static void rendering() {
        //? if fabric && >=26.2 {
        /*// 26.2 draws from what the frame collects: the hero and the props are handed in with the rest
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(c ->
                ClientEvents.renderLevel(c.poseStack(), c.levelState().cameraRenderState.pos, ClientEvents.partialTick(), c.submitNodeCollector()));
        net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(c -> cinematicarrival.client.render.Gui3D.create(null));
        *///?} elif fabric && >=26.1 {
        /*net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.AFTER_SOLID_FEATURES.register(c ->
                ClientEvents.renderLevel(c.poseStack(), c.levelState().cameraRenderState.pos, ClientEvents.partialTick()));
        // the GUI's 3D scenes (the library, the settings' rift) are drawn into a texture of their own
        net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(c -> cinematicarrival.client.render.Gui3D.create(c.bufferSource()));
        *///?} elif fabric && >=1.21.11 {
        /*net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(c ->
                ClientEvents.renderLevel(c.matrices(), c.worldState().cameraRenderState.pos, ClientEvents.partialTick()));
        // the GUI's 3D scenes (the library, the settings' rift) are drawn into a texture of their own
        net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(c -> cinematicarrival.client.render.Gui3D.create(c.vertexConsumers()));
        *///?} elif fabric {
        /*net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(c ->
                ClientEvents.renderLevel(c.matrixStack(), c.camera().getPosition(), ClientEvents.partialTick()));
        *///?} elif forge {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLevelStageEvent r) -> {
            if (r.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES)
                ClientEvents.renderLevel(r.getPoseStack(), r.getCamera().getPosition(), r.getPartialTick());
        });
        *///?} else {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent r) -> {
            if (r.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES)
                ClientEvents.renderLevel(r.getPoseStack(), r.getCamera().getPosition(), r.getPartialTick().getGameTimeDeltaPartialTick(false));
        });
        //?}
    }

    /** Fabric: the server's intros (on NeoForge and Forge, Network registers both directions itself). */
    static void receive() {
        //? if fabric && >=1.21 {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(cinematicarrival.Network.PlayIntro.TYPE,
                (p, ctx) -> FilmManager.fromServer(p.scene(), p.replay(), p.texts()));
        *///?} elif fabric {
        /*net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(CinematicArrival.id("play_intro"), (mc, handler, buf, out) -> {
            cinematicarrival.Network.PlayIntro p = cinematicarrival.Network.PlayIntro.read(buf);
            mc.execute(() -> FilmManager.fromServer(p.scene(), p.replay(), p.texts()));
        });
        *///?}
    }

    /** Resources reloaded: textures made from them are stale, and the theme's pages are checked again. */
    private static void reloaded() {
        ActorRenderer.reset();
        HudOverlay.reset();
        cinematicarrival.client.render.BookTextures.reset();
        cinematicarrival.client.scenes.NewChapter.reset();
        Theme.check();
    }
}
