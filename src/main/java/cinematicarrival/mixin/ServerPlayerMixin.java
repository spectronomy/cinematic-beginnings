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
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    //? if >=1.21.11 {
    /*@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$shield(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?} else {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void cinematic_beginning$shield(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?}
        if (ServerHooks.shield((ServerPlayer) (Object) this, source)) cir.setReturnValue(false);
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void cinematic_beginning$respawn(ServerPlayer from, boolean keepEverything, CallbackInfo ci) {
        ServerHooks.onRespawn(from, (ServerPlayer) (Object) this);
    }
}
