package cinematicarrival.client;

//? if >=1.21 {
import net.neoforged.neoforge.common.ModConfigSpec;
//?} else
/*import net.minecraftforge.common.ModConfigSpec;*/

import java.util.List;

/** Client settings (config/cinematic_beginning-client.toml), edited from the in-game settings screen. */
public final class Config {
    public enum Mode { AUTO, RANDOM, FIXED }

    /** Colour of the rift in Into the Unknown; swatch is the colour of its name in the settings. */
    public enum PortalColor {
        BLUE(0x5FD0F0), PURPLE(0xB070F0), GREEN(0x58D884), RED(0xFF6A3C), GOLD(0xF8C850),
        PINK(0xF070B8), AQUA(0x4CDCC8), FROST(0xC8DCF0), VOID(0x9C88E8), RANDOM(0xE0E0E0);
        public final int swatch;
        PortalColor(int swatch) { this.swatch = swatch; }
    }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = B.comment("Play an intro when you first arrive in a new world").define("enabled", true);
    public static final ModConfigSpec.EnumValue<Mode> MODE = B.comment("AUTO: suited to the place, RANDOM: any that fits, FIXED: always the chosen scene (if it fits)")
            .defineEnum("mode", Mode.AUTO);
    public static final ModConfigSpec.ConfigValue<String> FIXED_SCENE = B.define("fixedScene", "newchapter");
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED = cinematicarrival.ServerConfig.strings(B.comment("Scenes that are never picked"), "disabledScenes");
    public static final ModConfigSpec.EnumValue<PortalColor> PORTAL_COLOR = B.comment("Colour of the rift in Into the Unknown").defineEnum("portalColor", PortalColor.PURPLE);
    public static final ModConfigSpec.BooleanValue LETTERBOX = B.define("letterbox", false);
    public static final ModConfigSpec.BooleanValue DIALOGUE = B.comment("Character and narrator lines").define("dialogue", true);
    public static final ModConfigSpec.BooleanValue SUBTITLES = B.comment("Show lines as text").define("subtitles", true);
    public static final ModConfigSpec.BooleanValue SUBTITLE_BACKGROUND = B.comment("A faint grey backdrop behind the lines, so they read without the cinema bars")
            .define("subtitleBackground", true);
    public static final ModConfigSpec.BooleanValue SKIP_HINT = B.define("skipHint", true);
    public static final ModConfigSpec.BooleanValue CALM = B.comment("Calm camera: no handheld shake, and soft fades through black instead of camera flights between shots")
            .define("calmCamera", false);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LINES_UNKNOWN = cinematicarrival.ServerConfig.strings(B.comment("Your own lines for Into the Unknown, one picked at random (empty: the built-in ones)"), "linesIntoTheUnknown");
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LINES_CHAPTER = cinematicarrival.ServerConfig.strings(B.comment("Your own narrator lines for New Chapter, one picked at random (empty: the built-in ones)"), "linesNewChapter");
    public static final ModConfigSpec.ConfigValue<String> CHAPTER_TITLE = B.comment("The heading in New Chapter (empty: \"Chapter One\")").define("chapterTitle", "");
    public static final ModConfigSpec.ConfigValue<String> CHAPTER_NAME = B.comment("The name under the heading (empty: the world's or server's name)").define("chapterName", "");
    public static final ModConfigSpec.ConfigValue<String> DIVIDER_COLOR = B.comment("Colour of the ornament under the chapter heading, #RRGGBB")
            .define("dividerColor", "#C5AE7C", o -> o instanceof String s && s.matches("#[0-9a-fA-F]{6}"));
    public static final ModConfigSpec.BooleanValue BLINKING = B.comment("The character blinks, over the eyes marked on the skin (eyeAreas)").define("blinking", false);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> EYES = cinematicarrival.ServerConfig.strings(
            B.comment("The eyes marked on each skin in the settings: <skin texture>=<64-bit mask of the 8x8 face, hex>"), "eyeAreas");
    public static final ModConfigSpec.DoubleValue MUSIC_VOLUME = B.defineInRange("musicVolume", 0.8, 0, 1);
    public static final ModConfigSpec.DoubleValue EFFECTS_VOLUME = B.defineInRange("effectsVolume", 1.0, 0, 1);
    public static final ModConfigSpec.ConfigValue<String> LAST = B.comment("Last scene played, so the next one differs").define("lastScene", "");

    public static final ModConfigSpec SPEC = B.build();

    /**
     * Custom lines for a line key of the scenes (Film.say): the player's own, else the server's, blank ones left out;
     * empty: the built-in lines.
     */
    public static List<String> customLines(String key) {
        List<? extends String> own = switch (key) {
            case "unknown" -> LINES_UNKNOWN.get();
            case "chapter" -> LINES_CHAPTER.get();
            default -> List.of();
        };
        List<String> lines = own.stream().map(String::strip).filter(l -> !l.isEmpty()).map(String.class::cast).toList();
        return !lines.isEmpty() ? lines : FilmManager.serverTexts().lines().getOrDefault(key, List.of());
    }

    /** The chapter heading: the player's own, else the server's; empty: the built-in "Chapter One". */
    public static String chapterTitle() { return firstSet(CHAPTER_TITLE.get(), FilmManager.serverTexts().chapterTitle()); }

    /** The name under the heading: the player's own, else the server's; empty: the world's or server's name. */
    public static String chapterName() { return firstSet(CHAPTER_NAME.get(), FilmManager.serverTexts().chapterName()); }

    /** The ornament's colour as 0xRRGGBB. */
    public static int dividerColor() { return Integer.parseInt(DIVIDER_COLOR.get().substring(1), 16); }

    private static String firstSet(String own, String server) { return !own.isBlank() ? own.strip() : server.strip(); }

    public static boolean disabled(String id) { return DISABLED.get().contains(id); }

    /** The face pixels marked as eyes on this skin (bit y * 8 + x of the 8x8 face), 0 for none. */
    public static long eyeMask(net.minecraft.resources.ResourceLocation skin) { return eyeMask(EYES.get(), skin); }

    static long eyeMask(List<? extends String> all, net.minecraft.resources.ResourceLocation skin) {
        String key = skin + "=";
        for (String e : all)
            if (e.startsWith(key)) {
                try { return Long.parseUnsignedLong(e.substring(key.length()), 16); } catch (NumberFormatException ex) { return 0; }
            }
        return 0;
    }

    /** The list with this skin's eyes replaced (0: forgotten). */
    static List<String> withEyeMask(List<? extends String> all, net.minecraft.resources.ResourceLocation skin, long mask) {
        var list = new java.util.ArrayList<String>();
        for (String e : all) if (!e.startsWith(skin + "=")) list.add(e);
        if (mask != 0) list.add(skin + "=" + Long.toHexString(mask));
        return list;
    }

    public static void setDisabled(String id, boolean off) {
        var list = new java.util.ArrayList<String>(DISABLED.get());
        list.remove(id);
        if (off) list.add(id);
        DISABLED.set(list);
    }

    private Config() {}
}
