package cinematicarrival;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21 {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}

/** The mod's two messages. Both sides may lack the mod: nothing is sent to (or expected from) a side without it. */
public final class Network {
    static final ResourceLocation PLAY_INTRO = CinematicArrival.id("play_intro"), FILM_STATE = CinematicArrival.id("film_state");

    /**
     * Server → client: play the intro now. scene: the one the server asks for, empty for the player's own setting;
     * replay: an operator's /cinematic replay, played like a preview rather than as a first arrival.
     */
    public record PlayIntro(String scene, boolean replay, Texts texts) /*? if >=1.21 {*/ implements CustomPacketPayload /*?}*/ {
        public void write(FriendlyByteBuf b) { b.writeUtf(scene); b.writeBoolean(replay); texts.write(b); }
        public static PlayIntro read(FriendlyByteBuf b) { return new PlayIntro(b.readUtf(), b.readBoolean(), Texts.read(b)); }
        //? if >=1.21 {
        public static final Type<PlayIntro> TYPE = new Type<>(PLAY_INTRO);
        public static final StreamCodec<FriendlyByteBuf, PlayIntro> CODEC = CustomPacketPayload.codec(PlayIntro::write, PlayIntro::read);
        @Override public Type<PlayIntro> type() { return TYPE; }
        //?}
    }

    /**
     * What the server's films say (ServerConfig): lines per line key of the scenes ("chapter", "unknown"), and the
     * chapter heading and name. Empty ones leave the player's own or the built-in text.
     */
    public record Texts(Map<String, List<String>> lines, String chapterTitle, String chapterName) {
        public static final int LINE = 200, TITLE = 64, LINES = 16;
        public static final Texts NONE = new Texts(Map.of(), "", "");

        void write(FriendlyByteBuf b) {
            b.writeVarInt(lines.size());
            lines.forEach((key, list) -> {
                b.writeUtf(key, 32);
                b.writeVarInt(list.size());
                for (String l : list) b.writeUtf(l, LINE);
            });
            b.writeUtf(chapterTitle, TITLE);
            b.writeUtf(chapterName, TITLE);
        }

        static Texts read(FriendlyByteBuf b) {
            Map<String, List<String>> lines = new HashMap<>();
            for (int keys = b.readVarInt(); keys > 0; keys--) {
                String key = b.readUtf(32);
                int n = b.readVarInt();
                if (n > LINES) throw new io.netty.handler.codec.DecoderException(n + " lines, at most " + LINES);
                List<String> list = new ArrayList<>(n);
                for (int i = 0; i < n; i++) list.add(b.readUtf(LINE));
                lines.put(key, list);
            }
            return new Texts(lines, b.readUtf(TITLE), b.readUtf(TITLE));
        }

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
    public record FilmState(boolean playing) /*? if >=1.21 {*/ implements CustomPacketPayload /*?}*/ {
        public void write(FriendlyByteBuf b) { b.writeBoolean(playing); }
        public static FilmState read(FriendlyByteBuf b) { return new FilmState(b.readBoolean()); }
        //? if >=1.21 {
        public static final Type<FilmState> TYPE = new Type<>(FILM_STATE);
        public static final StreamCodec<FriendlyByteBuf, FilmState> CODEC = CustomPacketPayload.codec(FilmState::write, FilmState::read);
        @Override public Type<FilmState> type() { return TYPE; }
        //?}
    }

    //? if forge {
    /*public static final net.minecraftforge.network.simple.SimpleChannel CHANNEL = net.minecraftforge.network.NetworkRegistry.newSimpleChannel(
            CinematicArrival.id("main"), () -> "3", net.minecraftforge.network.NetworkRegistry.acceptMissingOr("3"),
            net.minecraftforge.network.NetworkRegistry.acceptMissingOr("3")); // vanilla clients and servers can still connect
    *///?}

    static void register() {
        //? if fabric && >=1.21 {
        /*net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(PlayIntro.TYPE, PlayIntro.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(FilmState.TYPE, FilmState.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(FilmState.TYPE,
                (p, ctx) -> ServerHooks.filmState(ctx.player(), p.playing()));
        *///?} elif fabric {
        /*net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(FILM_STATE, (server, player, handler, buf, out) -> {
            FilmState p = FilmState.read(buf);
            server.execute(() -> ServerHooks.filmState(player, p.playing()));
        });
        *///?} elif forge {
        /*CHANNEL.messageBuilder(PlayIntro.class, 0, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayIntro::write).decoder(PlayIntro::read).consumerMainThread((p, ctx) -> {
                    if (Platform.isClient()) cinematicarrival.client.FilmManager.fromServer(p.scene(), p.replay(), p.texts());
                }).add();
        CHANNEL.messageBuilder(FilmState.class, 1, net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER)
                .encoder(FilmState::write).decoder(FilmState::read)
                .consumerMainThread((p, ctx) -> ServerHooks.filmState(ctx.get().getSender(), p.playing())).add();
        *///?} else {
        net.neoforged.fml.ModLoadingContext.get().getActiveContainer().getEventBus().addListener(
                (net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) -> {
                    var r = e.registrar("3").optional(); // vanilla clients and servers can still connect
                    r.playToClient(PlayIntro.TYPE, PlayIntro.CODEC, (p, ctx) -> {
                        if (Platform.isClient()) cinematicarrival.client.FilmManager.fromServer(p.scene(), p.replay(), p.texts());
                    });
                    r.playToServer(FilmState.TYPE, FilmState.CODEC, (p, ctx) -> ServerHooks.filmState((ServerPlayer) ctx.player(), p.playing()));
                });
        //?}
    }

    /** Whether this player's client has the mod (and so can play an intro). */
    static boolean hasMod(ServerPlayer p) {
        //? if fabric && >=1.21 {
        /*return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, PlayIntro.TYPE);
        *///?} elif fabric {
        /*return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, PLAY_INTRO);
        *///?} elif forge {
        /*return CHANNEL.isRemotePresent(p.connection.connection);
        *///?} else {
        return p.connection.hasChannel(PlayIntro.TYPE);
        //?}
    }

    static void send(ServerPlayer p, PlayIntro m) {
        //? if fabric && >=1.21 {
        /*net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, m);
        *///?} elif fabric {
        /*var b = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        m.write(b);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, PLAY_INTRO, b);
        *///?} elif forge {
        /*CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), m);
        *///?} else {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, m);
        //?}
    }

    private Network() {}
}
