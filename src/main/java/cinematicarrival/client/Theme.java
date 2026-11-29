package cinematicarrival.client;

import cinematicarrival.CinematicArrival;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.flag.FeatureFlagSet;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A modpack's own look for the films (docs/MODPACKS.md): config/cinematic_beginning/theme, laid out like a resource
 * pack (assets/cinematic_beginning/...), is always on and above every other pack, so it ships with the pack's config
 * and nobody has to switch it on. Its page art is checked whenever resources load.
 */
final class Theme {
    static final Path DIR = FMLPaths.CONFIGDIR.get().resolve(CinematicArrival.ID).resolve("theme");
    private static final int PAGE_W = 80, PAGE_H = 128;
    private static final Component NAME = Component.literal("Cinematic: Beginning theme");
    private static final Logger LOG = LogUtils.getLogger();

    /** The folder as a resource pack, looked for on every reload, so F3+T picks up a folder made meanwhile. */
    static void addPack(AddPackFindersEvent e) {
        if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
        e.addRepositorySource(add -> {
            if (!Files.isDirectory(DIR)) return;
            var info = new PackLocationInfo(CinematicArrival.ID + "/theme", NAME, PackSource.BUILT_IN, Optional.empty());
            var meta = new Pack.Metadata(Component.literal("config/" + CinematicArrival.ID + "/theme"), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of(), false);
            add.accept(new Pack(info, new PathPackResources.PathResourcesSupplier(DIR), meta, new PackSelectionConfig(true, Pack.Position.TOP, false)));
        });
    }

    /** The theme's page art: a wrong size or an unreadable file goes to the log and to a toast with the file's name. */
    static void check() {
        Path gui = DIR.resolve("assets/" + CinematicArrival.ID + "/textures/gui");
        if (!Files.isDirectory(gui)) return;
        List<Component> problems = new ArrayList<>();
        try (var pages = Files.newDirectoryStream(gui, "page_*.png")) {
            for (Path p : pages) {
                String name = p.getFileName().toString();
                try (InputStream in = Files.newInputStream(p); NativeImage img = NativeImage.read(in)) {
                    if (img.getWidth() != PAGE_W || img.getHeight() != PAGE_H)
                        problems.add(Component.translatable("cinematic_beginning.theme.size", name, img.getWidth(), img.getHeight(), PAGE_W, PAGE_H));
                    else if (!inTwos(img))
                        LOG.info("[cinematic_beginning] theme: {} is not drawn in 2x2 pixels like the built-in pages (fine if meant)", name);
                } catch (Exception ex) {
                    problems.add(Component.translatable("cinematic_beginning.theme.unreadable", name));
                }
            }
        } catch (Exception ex) {
            LOG.warn("[cinematic_beginning] theme: could not look through {}", gui, ex);
        }
        for (Component c : problems) LOG.warn("[cinematic_beginning] theme {}: {}", DIR, c.getString());
        if (!problems.isEmpty()) SystemToast.addOrUpdate(Minecraft.getInstance().getToasts(), SystemToast.SystemToastId.PACK_LOAD_FAILURE, NAME, problems.get(0));
    }

    /** Every 2x2 cell of one colour: the built-in pages' pixel size. */
    private static boolean inTwos(NativeImage img) {
        for (int y = 0; y < img.getHeight(); y += 2)
            for (int x = 0; x < img.getWidth(); x += 2) {
                int c = img.getPixelRGBA(x, y);
                if (img.getPixelRGBA(x + 1, y) != c || img.getPixelRGBA(x, y + 1) != c || img.getPixelRGBA(x + 1, y + 1) != c) return false;
            }
        return true;
    }

    /**
     * The film's music: a theme's (or any resource pack's) sound event cinematic_beginning:music.&lt;scene&gt;, or
     * cinematic_beginning:music for every scene, else the scene's own; null for none.
     */
    static @Nullable SoundEvent music(String scene, @Nullable Holder<SoundEvent> own) {
        for (String name : new String[]{"music." + scene, "music"}) {
            ResourceLocation id = ResourceLocation.tryBuild(CinematicArrival.ID, name);
            if (id != null && Minecraft.getInstance().getSoundManager().getSoundEvent(id) != null) {
                LOG.info("[cinematic_beginning] music from the resources: {}", id);
                return SoundEvent.createVariableRangeEvent(id);
            }
        }
        return own == null ? null : own.value();
    }

    private Theme() {}
}
