package cinematicarrival;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Decides who gets an intro and shields them while it plays. Touches nothing in the world. Called from the mixins in cinematicarrival.mixin. */
public final class ServerHooks {
    /** On a player once they have had (or skipped) their arrival in this world; kept through death, so it never replays. */
    public static final String ARRIVED = CinematicArrival.ID + ".arrived";
    /** Players inside a film -> server tick when the shield expires on its own (a client that never reports back). */
    private static final Map<UUID, Long> PROTECTED = new HashMap<>();
    /** Newcomers -> tick to give up on them: some loaders only learn a little after login whether the client has the mod. */
    private static final Map<UUID, Long> WAITING = new HashMap<>();
    private static final long MAX_FILM_TICKS = 20 * 120, MAX_WAIT_TICKS = 20 * 5;
    private static long tick;

    public static void onLogin(ServerPlayer p) {
        if (p.getTags().contains(ARRIVED)) return;
        p.addTag(ARRIVED); // marked now: a crash or quit mid-film must not replay it
        // a world that already had this player before the mod was installed: no intro for a veteran
        if (p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 20 * 30) return;
        if (ServerConfig.INTRO.get()) WAITING.put(p.getUUID(), tick + MAX_WAIT_TICKS);
    }

    public static void onRespawn(ServerPlayer from, ServerPlayer to) {
        if (from.getTags().contains(ARRIVED)) to.addTag(ARRIVED);
    }

    /** /cinematic replay [players] [scene]: operators only, it is a tool for building worlds and for development. */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("cinematic").requires(s ->
                //? if >=1.21.11 {
                /*s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                *///?} else
                s.hasPermission(2))
                .then(Commands.literal("replay")
                        .executes(c -> replay(c.getSource(), List.of(c.getSource().getPlayerOrException()), ""))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(c -> replay(c.getSource(), EntityArgument.getPlayers(c, "players"), ""))
                                .then(Commands.argument("scene", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(CinematicArrival.SCENES, b))
                                        .executes(c -> replay(c.getSource(), EntityArgument.getPlayers(c, "players"), StringArgumentType.getString(c, "scene")))))));
    }

    /** scene: any id, an addon's too; a client without it plays another (the server cannot know client scenes). */
    private static int replay(CommandSourceStack source, Collection<ServerPlayer> players, String scene) {
        int sent = 0;
        for (ServerPlayer p : players) {
            if (!Network.hasMod(p)) continue; // nothing to play it with
            protect(p);
            Network.send(p, new Network.PlayIntro(scene, true, Network.Texts.fromConfig()));
            sent++;
        }
        int n = sent;
        if (n == 0) source.sendFailure(Component.translatableWithFallback("cinematic_beginning.command.no_mod", "None of them has the mod installed"));
        else source.sendSuccess(() -> Component.translatableWithFallback("cinematic_beginning.command.replay", "Replaying the intro for %s player(s)", n), true);
        return n;
    }

    static void filmState(ServerPlayer p, boolean playing) {
        if (p == null) return;
        if (!playing) { PROTECTED.remove(p.getUUID()); return; }
        // previews: only where the shield cannot be abused
        var server = p.level().getServer();
        if (PROTECTED.containsKey(p.getUUID()) || server != null && (server.isSingleplayerOwner(
                //? if >=1.21.11 {
                /*p.nameAndId()
                *///?} else
                p.getGameProfile()
        ) || isOp(p))) protect(p);
    }

    /** An operator (permission level 2). */
    public static boolean isOp(Player p) {
        //? if >=1.21.11 {
        /*return p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        *///?} else
        return p.hasPermissions(2);
    }

    private static void protect(ServerPlayer p) {
        PROTECTED.put(p.getUUID(), tick + MAX_FILM_TICKS);
    }

    static boolean isProtected(Player p) {
        return !p.level().isClientSide() && PROTECTED.containsKey(p.getUUID());
    }

    public static void onLogout(ServerPlayer p) {
        PROTECTED.remove(p.getUUID());
        WAITING.remove(p.getUUID());
    }

    public static void onTick(MinecraftServer server) {
        tick++;
        if (!PROTECTED.isEmpty()) PROTECTED.values().removeIf(until -> until < tick);
        if (WAITING.isEmpty()) return;
        WAITING.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) return true;
            if (!Network.hasMod(p)) return e.getValue() < tick; // a client without the mod, once it is clear
            protect(p);
            Network.send(p, new Network.PlayIntro(ServerConfig.SCENE.get(), false, Network.Texts.fromConfig()));
            return true;
        });
    }

    /** Whether to refuse this hurt: a player inside a film takes no damage, except what nothing may stop (the void, /kill). */
    public static boolean shield(Player p, DamageSource source) {
        return isProtected(p) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** Whether to refuse a mob this target: nothing hunts a player inside a film. */
    public static boolean unseen(Object target) {
        return target instanceof Player p && isProtected(p);
    }

    private ServerHooks() {}
}
