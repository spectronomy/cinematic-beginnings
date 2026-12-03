package cinematicarrival.client;

import cinematicarrival.CinematicArrival;
import cinematicarrival.client.scene.Film;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;

import java.util.List;

/**
 * Development only (gradlew runAutotest sets -Dcinematic_beginning.autotest=...): creates a world through the normal
 * screens, records the real intro, then plays scenes in places that suit them, saving screenshots to
 * run-autotest/screenshots. Inert in a normal game.
 */
final class DevAutotest {
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> PLAINS = cinematicarrival.client.scene.Env.common("plains");
    private static final String SPEC = System.getProperty("cinematic_beginning.autotest", "");
    private static final Logger LOG = LogUtils.getLogger();
    private record Case(String scene, TagKey<Biome> biome) {}
    private static final List<Case> ALL = List.of(
            new Case("newchapter", null), new Case("intotheunknown", null), new Case("intotheunknown", PLAINS),
            new Case("riftwater", PLAINS), // a ring of water round the spot: it must not show through the rift
            new Case("riftstep", PLAINS), // a lawn that drops a block on one side: the rift must take the level side
            new Case("riftfar", PLAINS), // a step round the spot: no level way out near it, the rift must stand farther out
            new Case("terrainwalk", null),
            new Case("eyes", null)); // the face up close while the head turns: avatar eyes must follow, blinking must close the eyes

    private static List<Case> cases;
    private static int phase, index = -1;
    private static long phaseAt;
    private static float lastShot = -10;
    private static Film watched;
    private static Class<?> lastScreen;
    private static boolean sawHud;
    private static boolean sawIntro, dressed, sawWait;

    static void tick() {
        if (SPEC.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (cases == null) {
            cases = SPEC.equals("all") ? ALL : ALL.stream().filter(c -> SPEC.contains(c.scene)).toList();
            // silent: the author works on other things while tests run (also for fresh game folders, e.g. a pack test)
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
            mc.options.pauseOnLostFocus = false; // and it goes on when they click into another window
            mc.options.save();
        }
        if (SPEC.contains("calm") && !Config.CALM.get()) Config.CALM.set(true); // -Pscenes=...,calm: the calm camera
        // blinking needs eyes marked in the settings: the test marks the rows where the skin has whites, as a player would
        if (!eyesMarked && mc.player != null) {
            eyesMarked = true;
            var skin = EyePicker.skin();
            var found = cinematicarrival.client.render.SkinEyes.auto(skin);
            long mask = 0;
            if (found != null) for (int x = 0; x < 8; x++) for (int y = found.top(); y <= found.bottom(); y++) mask |= 1L << (y * 8 + x);
            Config.EYES.set(Config.withEyeMask(Config.EYES.get(), skin, mask));
            Config.BLINKING.set(true);
            LOG.info("[autotest] eyes marked on {}: {}", skin, Long.toHexString(mask));
        }
        // safety net: never sit on the death screen waiting for someone to press Respawn
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            LOG.warn("[autotest] the player died, respawning");
            mc.player.respawn();
            mc.setScreen(null);
            return;
        }
        if (phase == 0 && mc.screen != null && mc.screen.getClass() != lastScreen) {
            lastScreen = mc.screen.getClass();
            LOG.info("[autotest] waiting for the title screen, on {}", lastScreen.getName());
            // NeoForge stops on other mods' loading warnings (an error would have stopped the game): go on past them
            if (lastScreen.getSimpleName().equals("LoadingErrorScreen")) mc.setScreen(new TitleScreen());
        }
        if (phase == 0 && mc.screen instanceof TitleScreen && mc.getOverlay() == null) { // resources loaded
            phase = 1;
            eyesSelfTest();
            //? if >=1.21.11 {
            /*var title = mc.screen;
            CreateWorldScreen.openFresh(mc, () -> mc.setScreen(title));
            *///?} else
            CreateWorldScreen.openFresh(mc, mc.screen);
        } else if (phase == 1 && mc.screen instanceof CreateWorldScreen c) {
            phase = 2;
            c.getUiState().setName("cinematic-autotest");
            c.getUiState().setSeed("arrival");
            try { // private in vanilla; reflection keeps the dev-only autotest free of access transformers
                var create = CreateWorldScreen.class.getDeclaredMethod("onCreate");
                create.setAccessible(true);
                create.invoke(c);
            } catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
        } else if (phase == 2 && mc.player != null) {
            if (!dressed) { dressed = true; wearFiguraAvatar(mc); }
            if (!sawWait && FilmManager.waitingFor() > 3000) { sawWait = true; shot(mc, "intro_waiting"); } // the loading dots
            Film f = FilmManager.film;
            if (f != null) { sawIntro = true; record(mc, f, "intro_" + f.id); }
            else if (sawIntro && !FilmManager.active()) { phase = 3; phaseAt = Util.getMillis(); shot(mc, "intro_after"); }
            else if (!sawIntro && Util.getMillis() - phaseAt > 0 && mc.player.tickCount > 1200) throw new IllegalStateException("No intro played");
        } else if (phase == 3 && !sawHud && Util.getMillis() - phaseAt > 1500) {
            sawHud = true;
            shot(mc, "intro_hud"); // the HUD and the hand are back after the fade
        } else if (phase == 3 && SPEC.contains("colours") && colourStep >= 0) {
            colourTour(mc);
        } else if (phase == 3 && SPEC.contains("config") && configStep >= 0) {
            configTour(mc);
        } else if (phase == 3 && Util.getMillis() - phaseAt > 2500 && sawHud) {
            if (++index >= cases.size()) { LOG.info("[autotest] done"); mc.stop(); return; }
            Case c = cases.get(index);
            phase = 4;
            phaseAt = Util.getMillis();
            watched = null;
            lastShot = -10;
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayer(id);
                //? if >=1.21.11 {
            /*var level = p.level();
            *///?} else
            var level = p.serverLevel();
                //? if >=26.1 {
                /*level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(), "time set " + (1500 + index * 700L));
                *///?} else
                level.setDayTime(1500 + index * 700L);
                BlockPos at = p.blockPosition();
                if (c.biome != null) {
                    Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(h -> h.is(c.biome), p.blockPosition(), 6400, 32, 64);
                    if (found != null) at = found.getFirst();
                }
                level.getChunk(at); // generate
                // stand on real ground: not on a tree trunk (the heightmap counts logs) or in water
                outer:
                for (int r = 0; r <= 24; r += 2)
                    for (int dx = -r; dx <= r; dx += 2)
                        for (int dz = -r; dz <= r; dz += 2) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            BlockPos q = at.offset(dx, 0, dz);
                            level.getChunk(q); // generate it first: an unmade chunk reports the bottom of the world, and that is a fall into the void
                            int qy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ());
                            if (qy <= level.getMinBuildHeight() + 1) continue;
                            var below = level.getBlockState(new BlockPos(q.getX(), qy - 1, q.getZ()));
                            if (!below.is(net.minecraft.tags.BlockTags.LOGS) && !below.is(net.minecraft.tags.BlockTags.LEAVES) && below.getFluidState().isEmpty()) { at = q; break outer; }
                        }
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
                if (c.scene.equals("terrainwalk")) {
                    // A reproducible one-block rise and drop; only this disposable test world is changed.
                    for (int dx = -6; dx <= 6; dx++) for (int dz = -3; dz <= 3; dz++) {
                        int top = y + (dx >= 0 && dx <= 2 ? 1 : 0);
                        for (int dy = -2; dy <= 4; dy++)
                            level.setBlock(new BlockPos(at.getX() + dx, y + dy, at.getZ() + dz),
                                    (y + dy < top ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 3);
                    }
                    at = at.offset(-4, 0, 0);
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                }
                if (c.scene.equals("riftstep")) // level grass, one block lower from two blocks out on the -x side
                    for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
                        BlockPos top = new BlockPos(at.getX() + dx, y - 1, at.getZ() + dz);
                        boolean low = dx <= -2;
                        level.setBlock(top.below(2), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 3);
                        level.setBlock(top.below(), (low ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : net.minecraft.world.level.block.Blocks.DIRT).defaultBlockState(), 3);
                        level.setBlock(top, (low ? net.minecraft.world.level.block.Blocks.AIR : net.minecraft.world.level.block.Blocks.GRASS_BLOCK).defaultBlockState(), 3);
                        for (int dy = 1; dy <= 4; dy++) level.setBlock(top.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                if (c.scene.equals("eyes")) // room for a camera in front of the face (only this disposable test world)
                    for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 3; dy++)
                        level.setBlock(new BlockPos(at.getX() + dx, y + dy, at.getZ() + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                if (c.scene.equals("riftfar")) { // a lawn with a 3x3 step a block high in the middle, where play begins
                    for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) {
                        BlockPos top = new BlockPos(at.getX() + dx, y - 1, at.getZ() + dz);
                        boolean step = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                        level.setBlock(top.below(), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 3);
                        level.setBlock(top, (step ? net.minecraft.world.level.block.Blocks.DIRT : net.minecraft.world.level.block.Blocks.GRASS_BLOCK).defaultBlockState(), 3);
                        level.setBlock(top.above(), (step ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 3);
                        for (int dy = 2; dy <= 5; dy++) level.setBlock(top.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                    y++;
                }
                if (c.scene.equals("riftwater")) // a flat lawn for the rift, ringed by water 5.5 to 10 blocks out: water behind the rift whichever way it stands
                    for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
                        double r = Math.sqrt(dx * dx + dz * dz);
                        if (r > 10) continue;
                        BlockPos top = new BlockPos(at.getX() + dx, y - 1, at.getZ() + dz);
                        level.setBlock(top.below(), net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState(), 3);
                        level.setBlock(top, (r < 5.5 ? net.minecraft.world.level.block.Blocks.GRASS_BLOCK : net.minecraft.world.level.block.Blocks.WATER).defaultBlockState(), 3);
                        for (int dy = 1; dy <= 4; dy++) level.setBlock(top.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                //? if >=1.21.11 {
                /*p.teleportTo(level, at.getX() + 0.5, y, at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0, true);
                *///?} else
                p.teleportTo(level, at.getX() + 0.5, y, at.getZ() + 0.5, p.getYRot(), 0);
                LOG.info("[autotest] case {} {} at {}", c.scene, c.biome == null ? "-" : c.biome.location(), at);
            });
        } else if (phase == 4 && Util.getMillis() - phaseAt > 6000) {
            phase = 5;
            if (cases.get(index).scene.equals("terrainwalk")) terrainWalk(mc);
            else if (cases.get(index).scene.equals("eyes")) eyesTest(mc);
            else replay(mc, cases.get(index).scene.startsWith("rift") ? "intotheunknown" : cases.get(index).scene);
        } else if (phase == 5) {
            Film f = FilmManager.film;
            if (f != null) { watched = f; record(mc, f, index + "_" + cases.get(index).scene + "_" + f.id); }
            else if (!FilmManager.active()) {
                if (watched == null) LOG.warn("[autotest] {} did not play here", cases.get(index).scene);
                phase = 3;
                phaseAt = Util.getMillis();
            }
        }
    }

    /** The hero face on, head turning left, right, down and up, then still for the blinks. */
    private static void eyesTest(Minecraft mc) {
        var env = new cinematicarrival.client.scene.Env(mc.level, mc.player.position());
        Film f = new Film("eyes", env, new java.util.Random(5), true);
        var a = f.actor;
        var IO = cinematicarrival.client.anim.Ease.IN_OUT;
        f.black.set(0);
        f.finalYaw = 0;
        a.start(cinematicarrival.client.anim.P.YAW, 0);
        float t = 1;
        a.to(t, 0.8f, IO, cinematicarrival.client.anim.P.HEAD_Y, 45);
        a.to(t += 1.6f, 1.2f, IO, cinematicarrival.client.anim.P.HEAD_Y, -45);
        a.to(t += 2.0f, 0.8f, IO, cinematicarrival.client.anim.P.HEAD_Y, 0, cinematicarrival.client.anim.P.HEAD_P, 30);
        a.to(t += 1.6f, 1.0f, IO, cinematicarrival.client.anim.P.HEAD_P, -25);
        a.to(t += 1.8f, 0.8f, IO, cinematicarrival.client.anim.P.HEAD_P, 0);
        t += 3;
        f.shot(0, t).from(new net.minecraft.world.phys.Vec3(0, 1.5, 1.6)).look(tt -> a.head(tt).subtract(env.anchor)).fov(38);
        f.handoff(t, 2);
        f.finish();
        FilmManager.film = f;
    }

    private static void terrainWalk(Minecraft mc) {
        var env = new cinematicarrival.client.scene.Env(mc.level, mc.player.position());
        Film f = new Film("terrainwalk", env, new java.util.Random(17), true);
        f.black.set(0);
        f.finalYaw = -90;
        f.actor.start(cinematicarrival.client.anim.P.YAW, -90);
        float there = f.actor.walk(0.8f, 8, 0, 1.2f);
        float back = f.actor.walk(there + 0.8f, 0, 0, 1.2f);
        float end = cinematicarrival.client.scene.Moves.turnInPlace(f, back + 0.5f, f.finalYaw);
        f.shot(0, end + 1).from(new net.minecraft.world.phys.Vec3(4, 3.2, 8))
                .look(t -> f.actor.head(t).subtract(env.anchor).add(0, -0.4, 0)).fov(55);
        f.handoff(end + 1, 2);
        f.finish();
        FilmManager.film = f;
    }

    /**
     * With Figura in the run (gradlew runAutotest -Pfigura) the player wears tools/figura-test-avatar: a red hat and
     * red cuffs, so the screenshots show whether the hero wears the avatar and whether it follows the hero's pose.
     */
    private static void wearFiguraAvatar(Minecraft mc) {
        if (!cinematicarrival.Platform.isLoaded("figura")) return;
        String own = System.getProperty("cinematic_beginning.autotest.avatar", ""); // -Pavatar=<folder>: another avatar
        java.nio.file.Path avatar = own.isEmpty() ? mc.gameDirectory.toPath().resolve("../tools/figura-test-avatar").normalize() : java.nio.file.Path.of(own);
        if (!java.nio.file.Files.isDirectory(avatar)) { LOG.warn("[autotest] no Figura test avatar at {}", avatar); return; }
        try {
            Class.forName("org.figuramc.figura.avatar.AvatarManager").getMethod("loadLocalAvatar", java.nio.file.Path.class).invoke(null, avatar);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not put on the Figura test avatar", e);
        }
        LOG.info("[autotest] wearing the Figura avatar {}", avatar);
    }

    /** Blink placement on a face with eyebrows right above the eyes, and on one without whites (must not blink). */
    private static void eyesSelfTest() {
        int skin = 0xFF6A8CC8, brow = 0xFF20304A, white = 0xFFFFFFFF, iris = 0xFFC05020; // ABGR
        try (var img = new com.mojang.blaze3d.platform.NativeImage(64, 64, true)) {
            for (int y = 8; y < 16; y++) for (int x = 8; x < 16; x++) img.setPixelRGBA(x, y, skin);
            for (int x : new int[]{9, 10, 13, 14}) img.setPixelRGBA(x, 11, brow); // eyebrows on row 3
            img.setPixelRGBA(9, 12, white); img.setPixelRGBA(10, 12, iris); img.setPixelRGBA(13, 12, iris); img.setPixelRGBA(14, 12, white);
            var e = cinematicarrival.client.render.SkinEyes.analyse(img, 1);
            if (e == null || e.top() != 4 || e.bottom() != 4 || e.onHat() || e.srcV()[1] != 10 || e.srcV()[5] != 10)
                throw new IllegalStateException("eyes self-test: " + e);
            // marked by hand (the settings): each column closes over its own rows, lids copy skin above the brow
            int[][] base = new int[8][8], hat = new int[8][8];
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) base[y][x] = cinematicarrival.client.render.Verts.abgr(img, 8 + x, 8 + y);
            long mask = 1L << 33 | 1L << 34 | 1L << 37 | 1L << 45; // (1,4) (2,4) (5,4) (5,5)
            var marked = cinematicarrival.client.render.SkinEyes.fromMask(new cinematicarrival.client.render.SkinEyes.Face(base, hat, 64), mask);
            if (marked == null || marked.colTop()[0] != -1 || marked.colTop()[1] != 4 || marked.colBottom()[1] != 4 || marked.colTop()[5] != 4 || marked.colBottom()[5] != 5
                    || marked.onHat() || marked.srcV()[1] != 10 || marked.srcV()[5] != 10 || cinematicarrival.client.render.SkinEyes.fromMask(new cinematicarrival.client.render.SkinEyes.Face(base, hat, 64), 0) != null)
                throw new IllegalStateException("eyes self-test, marked: " + marked);
            img.setPixelRGBA(9, 12, iris); img.setPixelRGBA(14, 12, iris); // no whites left: no blinking
            var none = cinematicarrival.client.render.SkinEyes.analyse(img, 1);
            if (none != null && none.top() >= 0) throw new IllegalStateException("eyes self-test, no whites: " + none);
            // a skin made for Entity Texture Features: its marker, blink type 3 (one closed row) on face row 4
            if (cinematicarrival.client.render.SkinEyes.etfBlink(img, 1) != null) throw new IllegalStateException("ETF blink without its marker");
            int[][] marker = {{1, 16, 0xFF0000FF}, {0, 16, 0xFF00007F}, {0, 17, 0xFF0000FF}, {2, 16, 0xFF00FF00}, {3, 16, 0xFF007F00},
                    {3, 17, 0xFF00FF00}, {0, 18, 0xFFFF0000}, {0, 19, 0xFF7F0000}, {1, 19, 0xFFFF0000}};
            for (int[] m : marker) img.setPixelRGBA(m[0], m[1], m[2]);
            img.setPixelRGBA(52, 16, 0xFF0000FF); // red: type 3
            img.setPixelRGBA(52, 19, 0xFF00FF00); // green: row 4
            for (int x = 12; x < 20; x++) img.setPixelRGBA(x, 16, brow);
            var frames = cinematicarrival.client.render.SkinEyes.etfBlink(img, 1);
            try {
                if (frames == null || frames[1] != null || cinematicarrival.client.render.Verts.abgr(frames[0], 11, 11) != brow || cinematicarrival.client.render.Verts.abgr(frames[0], 11, 12) != skin)
                    throw new IllegalStateException("ETF blink self-test");
            } finally {
                if (frames != null) for (var f : frames) if (f != null) f.close();
            }
            // the same skin as a loaded texture, read back from the GPU the way a player's skin is
            var textures = Minecraft.getInstance().getTextureManager();
            var id = CinematicArrival.id("autotest/etf_skin");
            var copy = new com.mojang.blaze3d.platform.NativeImage(64, 64, true);
            copy.copyFrom(img);
            textures.register(id, cinematicarrival.client.render.Verts.texture(copy));
            var own = cinematicarrival.client.render.SkinEyes.blink(id);
            if (own == null || own.half() != null || cinematicarrival.client.render.SkinEyes.of(id) != null)
                throw new IllegalStateException("ETF blink from a loaded skin: " + own);
            textures.release(id);
        }
        LOG.info("[autotest] eyes self-test passed");
    }

    private static int colourStep;
    private static boolean eyesMarked;

    /** -Pscenes=colours: the settings' live rift preview in every portal colour, colour_<name>.png. */
    private static void colourTour(Minecraft mc) {
        if (Util.getMillis() - phaseAt < 1500) return;
        phaseAt = Util.getMillis();
        var colours = Config.PortalColor.values();
        if (colourStep > 0) shot(mc, "colour_" + colours[colourStep - 1].name().toLowerCase(java.util.Locale.ROOT));
        if (colourStep >= colours.length - 1) { mc.setScreen(null); colourStep = -1; return; } // RANDOM last: no shot of its own
        Config.PORTAL_COLOR.set(colours[colourStep]);
        mc.setScreen(ConfigScreen.create(null));
        if (mc.screen instanceof dev.isxander.yacl3.gui.YACLScreen y) {
            y.tabNavigationBar.selectTab(1, false);
            for (int i = 0; i < 8; i++) tab(y); // focus the colour row
            hover(mc, 100, 164); // and rest the mouse on it: the description panel (with the preview) follows the mouse
        }
        colourStep++;
    }

    private static int configStep;

    /** Opens the settings, walks through every tab (focusing options so their previews show) and screenshots each. */
    private static void configTour(Minecraft mc) {
        if (Util.getMillis() - phaseAt < 1500) return;
        phaseAt = Util.getMillis();
        // tab index, how many times Tab is pressed, and which option row the mouse rests on (-1: none)
        int[][] plan = {{0, 2, -1}, {0, 3, -1}, {1, 1, -1}, {1, 4, -1}, {1, 5, -1}, {1, 6, -1}, {1, 7, -1}, {1, 8, -1},
                {2, 0, 0}, {2, 0, 4}, {2, 0, 5}, {2, 0, 6}, {3, 0, 0}, {3, 0, 1}, {3, 0, 2}, {3, 0, 3}, {4, 0, 0}};
        if (configStep > 0) shot(mc, "config_" + (configStep - 1)); // the previous step, drawn for a while by now
        if (configStep == 0) mc.setScreen(ConfigScreen.create(null));
        if (configStep >= plan.length) { mc.setScreen(null); configStep = -1; return; }
        if (mc.screen instanceof dev.isxander.yacl3.gui.YACLScreen y) {
            y.tabNavigationBar.selectTab(plan[configStep][0], false);
            for (int i = 0; i < plan[configStep][1]; i++) tab(y);
            if (plan[configStep][2] >= 0) hover(mc, 100, 18 + plan[configStep][2] * 22);
            if (plan[configStep][0] == 2 && plan[configStep][2] == 6) clickFace(y);
        }
        configStep++;
    }

    /**
     * Clicks the eye picker's top left face pixel (hair) through the screen, as the mouse would: the next shot must
     * show it framed as eye (the change stays pending, the screen is closed without saving).
     */
    private static void clickFace(dev.isxander.yacl3.gui.YACLScreen screen) {
        var picker = find(screen);
        if (picker == null) throw new IllegalStateException("no eye picker in the presentation tab");
        double x = picker.getDimension().x() + 9, y = picker.getDimension().y() + 23; // the face starts at (+4, +18), 11 a pixel
        //? if >=1.21.11 {
        /*var press = new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(0, 0));
        boolean took = screen.mouseClicked(press, false);
        screen.mouseReleased(press);
        *///?} else {
        boolean took = screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
        //?}
        LOG.info("[autotest] eye picker click at {}, {}: {}", (int) x, (int) y, took ? "taken" : "NOT TAKEN");
    }

    private static dev.isxander.yacl3.gui.AbstractWidget find(net.minecraft.client.gui.components.events.GuiEventListener l) {
        if (l instanceof dev.isxander.yacl3.gui.AbstractWidget w && w.getClass().getEnclosingClass() == EyePicker.class) return w;
        if (l instanceof net.minecraft.client.gui.components.events.ContainerEventHandler c)
            for (var child : c.children()) {
                var found = find(child);
                if (found != null) return found;
            }
        return null;
    }

    /**
     * Plays a scene the way an operator would, through the server's /cinematic replay (command, packet, client), after
     * checking once that the same command is refused to a player who is not an operator.
     */
    private static void replay(Minecraft mc, String scene) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            var parse = server.getCommands().getDispatcher().parse("cinematic replay", player.createCommandSourceStack());
            boolean refused = parse.getReader().canRead() || parse.getContext().getCommand() == null;
            LOG.info("[autotest] /cinematic replay for a player without op: {}", refused ? "refused" : "ALLOWED");
            if (!refused) throw new IllegalStateException("/cinematic replay must be for operators only");
            if (SPEC.contains("servertexts")) { // -Pscenes=...,servertexts: texts as a server admin would set them
                cinematicarrival.ServerConfig.LINES_CHAPTER.set(List.of("Welcome to the test server! Mind the creepers, and have fun."));
                cinematicarrival.ServerConfig.LINES_UNKNOWN.set(List.of("So this is the test server..."));
                cinematicarrival.ServerConfig.CHAPTER_TITLE.set("A very long chapter heading set by the server admin");
                cinematicarrival.ServerConfig.CHAPTER_NAME.set("Test Server");
            }
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "cinematic replay @a " + scene);
        });
    }

    /** Puts the mouse over a point of the GUI, so hover descriptions show. */
    private static void hover(Minecraft mc, double guiX, double guiY) {
        try {
            double k = mc.getWindow().getGuiScale();
            for (String n : new String[]{"xpos", "ypos"}) {
                var fld = net.minecraft.client.MouseHandler.class.getDeclaredField(n);
                fld.setAccessible(true);
                fld.setDouble(mc.mouseHandler, (n.equals("xpos") ? guiX : guiY) * k);
            }
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** Frames per second of film to save (-Dcinematic_beginning.autotest.fps, default 1). */
    private static final float FPS = Float.parseFloat(System.getProperty("cinematic_beginning.autotest.fps", "1"));

    private static void record(Minecraft mc, Film f, String prefix) {
        float t = f.time(0);
        if (t - lastShot >= 1 / FPS - 1e-4f) {
            lastShot = lastShot < 0 ? t : lastShot + 1 / FPS * Math.max(1, (int) ((t - lastShot) * FPS)); // keep to the grid
            shot(mc, String.format(java.util.Locale.ROOT, "%s_%06.2f", prefix, t));
        }
    }

    private static void shot(Minecraft mc, String name) {
        //? if >=1.21.11 {
        /*Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), 1, msg -> {});
        *///?} else
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {});
    }

    private static void tab(net.minecraft.client.gui.screens.Screen s) {
        //? if >=1.21.11 {
        /*s.keyPressed(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_TAB, 0, 0));
        *///?} else
        s.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_TAB, 0, 0);
    }

    private DevAutotest() {}
}
