package cinematicarrival;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Network {
    /**
     * Server → client: play the intro now. scene: the one the server asks for, empty for the player's own setting;
     * replay: an operator's /cinematic replay, played like a preview rather than as a first arrival.
     */
    public record PlayIntro(String scene, boolean replay, Texts texts) implements CustomPacketPayload {
        public static final Type<PlayIntro> TYPE = new Type<>(CinematicArrival.id("play_intro"));
        public static final StreamCodec<ByteBuf, PlayIntro> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, PlayIntro::scene, ByteBufCodecs.BOOL, PlayIntro::replay, Texts.CODEC, PlayIntro::texts, PlayIntro::new);
        @Override public Type<PlayIntro> type() { return TYPE; }
    }

    /**
     * What the server's films say (ServerConfig): lines per line key of the scenes ("chapter", "unknown"), and the
     * chapter heading and name. Empty ones leave the player's own or the built-in text.
     */
    public record Texts(Map<String, List<String>> lines, String chapterTitle, String chapterName) {
        public static final int LINE = 200, TITLE = 64, LINES = 16;
        public static final Texts NONE = new Texts(Map.of(), "", "");
        static final StreamCodec<ByteBuf, Texts> CODEC = StreamCodec.composite(
                ByteBufCodecs.<ByteBuf, String, List<String>, Map<String, List<String>>>map(HashMap::new, ByteBufCodecs.stringUtf8(32),
                        ByteBufCodecs.stringUtf8(LINE).apply(ByteBufCodecs.list(LINES))), Texts::lines,
                ByteBufCodecs.stringUtf8(TITLE), Texts::chapterTitle,
                ByteBufCodecs.stringUtf8(TITLE), Texts::chapterName,
                Texts::new);

        /** The server's texts, cut to what the packet carries (a hand-edited config may hold more). */
        static Texts fromConfig() {
            return new Texts(Map.of("chapter", fit(ServerConfig.LINES_CHAPTER.get()), "unknown", fit(ServerConfig.LINES_UNKNOWN.get())),
                    cut(ServerConfig.CHAPTER_TITLE.get(), TITLE), cut(ServerConfig.CHAPTER_NAME.get(), TITLE));
        }

        private static List<String> fit(List<? extends String> lines) {
            return lines.stream().map(String::strip).filter(l -> !l.isEmpty()).limit(LINES).map(l -> cut(l, LINE)).toList();
        }

        private static String cut(String s, int max) { return s.length() <= max ? s : s.substring(0, max); }
    }

    /** Client → server: a film started (true) or ended (false); the server protects the player in between. */
    public record FilmState(boolean playing) implements CustomPacketPayload {
        public static final Type<FilmState> TYPE = new Type<>(CinematicArrival.id("film_state"));
        public static final StreamCodec<ByteBuf, FilmState> CODEC = ByteBufCodecs.BOOL.map(FilmState::new, FilmState::playing);
        @Override public Type<FilmState> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("3").optional(); // vanilla clients and servers can still connect
        r.playToClient(PlayIntro.TYPE, PlayIntro.CODEC, (p, ctx) -> {
            if (FMLEnvironment.dist.isClient()) cinematicarrival.client.FilmManager.fromServer(p.scene(), p.replay(), p.texts());
        });
        r.playToServer(FilmState.TYPE, FilmState.CODEC, (p, ctx) -> ServerHooks.filmState((ServerPlayer) ctx.player(), p.playing()));
    }

    private Network() {}
}
