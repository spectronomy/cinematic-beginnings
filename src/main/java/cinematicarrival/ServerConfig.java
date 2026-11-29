package cinematicarrival;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * What a server (or a single-player world) asks of its players' intros: config/cinematic_beginning-server.toml for
 * every world (a world's own copy in serverconfig/ overrides it). The players' own settings decide everything else;
 * an intro they switched off stays off.
 */
public final class ServerConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue INTRO = B.comment("Play the intro for players who join this world for the first time")
            .define("introForNewPlayers", true);
    public static final ModConfigSpec.ConfigValue<String> SCENE = B
            .comment("The intro new players see: empty = each player's own setting, or a scene id (" + String.join(", ", CinematicArrival.SCENES)
                    + ", or an addon's); a player without that scene gets another")
            .define("scene", "", o -> o instanceof String s && s.matches("[a-z0-9_.\\-]*"));

    // what this server's films say, for every player on it (a player's own lines, set in their settings, still win)
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LINES_CHAPTER = B
            .comment("The narrator's line in New Chapter, e.g. a welcome to your server; one is picked at random (empty: the built-in ones). Keep it short: a line shows for at most about five seconds")
            .defineListAllowEmpty("linesNewChapter", List.of(), () -> "", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LINES_UNKNOWN = B
            .comment("What the hero says as the rift closes in Into the Unknown; one is picked at random (empty: the built-in ones)")
            .defineListAllowEmpty("linesIntoTheUnknown", List.of(), () -> "", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<String> CHAPTER_TITLE = B
            .comment("The heading in New Chapter (empty: \"Chapter One\" in the player's language)")
            .define("chapterTitle", "", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<String> CHAPTER_NAME = B
            .comment("The name under the heading, e.g. your server's name (empty: the world's name, or the server's as the player saved it)")
            .define("chapterName", "", o -> o instanceof String);

    public static final ModConfigSpec SPEC = B.build();

    private ServerConfig() {}
}
