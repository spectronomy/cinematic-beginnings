package cinematicarrival;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Decides who gets an intro and shields them while it plays. Touches nothing in the world. */
@EventBusSubscriber(modid = CinematicArrival.ID)
public final class ServerHooks {
    /** Players inside a film -> server tick when the shield expires on its own (a client that never reports back). */
    private static final Map<UUID, Long> PROTECTED = new HashMap<>();
    private static final long MAX_FILM_TICKS = 20 * 120;
    private static long tick;

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.getData(CinematicArrival.ARRIVED)) return;
        p.setData(CinematicArrival.ARRIVED, true); // marked now: a crash or quit mid-film must not replay it
        // a world that already had this player before the mod was installed: no intro for a veteran
        if (p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 20 * 30) return;
        if (!ServerConfig.INTRO.get() || !p.connection.hasChannel(Network.PlayIntro.TYPE)) return; // off here, or a client without the mod
        protect(p);
        PacketDistributor.sendToPlayer(p, new Network.PlayIntro(ServerConfig.SCENE.get(), false, Network.Texts.fromConfig()));
    }

    /** /cinematic replay [players] [scene]: operators only, it is a tool for building worlds and for development. */
    @SubscribeEvent
    static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("cinematic").requires(s -> s.hasPermission(2))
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
            if (!p.connection.hasChannel(Network.PlayIntro.TYPE)) continue; // nothing to play it with
            protect(p);
            PacketDistributor.sendToPlayer(p, new Network.PlayIntro(scene, true, Network.Texts.fromConfig()));
            sent++;
        }
        int n = sent;
        if (n == 0) source.sendFailure(Component.translatableWithFallback("cinematic_beginning.command.no_mod", "None of them has the mod installed"));
        else source.sendSuccess(() -> Component.translatableWithFallback("cinematic_beginning.command.replay", "Replaying the intro for %s player(s)", n), true);
        return n;
    }

    static void filmState(ServerPlayer p, boolean playing) {
        if (!playing) { PROTECTED.remove(p.getUUID()); return; }
        // previews: only where the shield cannot be abused
        var server = p.getServer();
        if (PROTECTED.containsKey(p.getUUID()) || server != null && (server.isSingleplayerOwner(p.getGameProfile()) || p.hasPermissions(2))) protect(p);
    }

    private static void protect(ServerPlayer p) {
        PROTECTED.put(p.getUUID(), tick + MAX_FILM_TICKS);
    }

    static boolean isProtected(Player p) {
        return !p.level().isClientSide && PROTECTED.containsKey(p.getUUID());
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { PROTECTED.remove(e.getEntity().getUUID()); }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post e) {
        tick++;
        if (!PROTECTED.isEmpty()) PROTECTED.values().removeIf(until -> until < tick);
    }

    @SubscribeEvent
    static void onDamage(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof Player p && isProtected(p) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            e.setCanceled(true);
    }

    @SubscribeEvent
    static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof Player p && isProtected(p)) e.setCanceled(true);
    }

    private ServerHooks() {}
}
