package cinematicarrival.mixin;

import cinematicarrival.ServerHooks;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

/** Server side on plain Minecraft, the same on every loader: see ServerHooks. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    //? if >=1.21 {
    private void cinematic_beginning$login(Connection c, ServerPlayer p, net.minecraft.server.network.CommonListenerCookie cookie, CallbackInfo ci) {
    //?} else
    /*private void cinematic_beginning$login(Connection c, ServerPlayer p, CallbackInfo ci) {*/
        ServerHooks.onLogin(p);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void cinematic_beginning$logout(ServerPlayer p, CallbackInfo ci) { ServerHooks.onLogout(p); }
}
