package cinematicarrival.client.render;

import cinematicarrival.client.anim.P;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

//? if >=1.21.11 {
/*/^* Not on 1.21.11 and later: Figura has no build there, and the hero is always drawn from the skin (ActorRenderer). ^/
public final class Puppet {
    static float[] pose;
    static final boolean failed = true, MODEL_MODS = false;

    static void draw(AbstractClientPlayer player, float[] v, Vec3 hips, float speed, PoseStack ps, MultiBufferSource buffers, int light) {}

    public static boolean isDrawing(Entity e) { return false; }
}
*///?} else {
/**
 * A stand-in for the actor, drawn by the player's own renderer. It carries the player's profile, so a mod that dresses
 * players (Figura) finds the player's avatar on it, and it takes the actor's pose (PlayerModelMixin). Never in the world.
 */
public final class Puppet extends RemotePlayer {
    /** From the hips down to the feet, where the player renderer stands a player: 0.751 model blocks at its scale. */
    private static final float HIPS = 0.751f * 0.9375f;
    private static Puppet current;
    /** The actor's channels while the stand-in is being drawn, null otherwise. */
    static float[] pose;
    /** Drawing it threw once: the actor renderer takes over for good, a film must never crash the game. */
    static boolean failed;
    /** Mods that give players their own models through the player renderer (Customizable Player Models, Ears). */
    static final boolean MODEL_MODS = cinematicarrival.Platform.isLoaded("cpm") || cinematicarrival.Platform.isLoaded("ears");

    private Puppet(ClientLevel level, GameProfile profile) { super(level, profile); }

    /** The pose stack stands at the actor's hips, turned, leaning and rolled like the actor. */
    static void draw(AbstractClientPlayer player, float[] v, Vec3 hips, float speed, PoseStack ps, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (current == null || current.level() != mc.level || !current.getUUID().equals(player.getUUID())) {
            current = new Puppet(mc.level, player.getGameProfile());
            LogUtils.getLogger().info("[cinematic_beginning] the hero is drawn by the player renderer (Figura avatar or custom model)");
        }
        Puppet p = current;
        p.entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, player.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION)); // hat, sleeves, cape
        float yaw = v[P.YAW.ordinal()];
        Vec3 feet = hips.subtract(0, HIPS, 0);
        p.setPos(feet);
        p.xo = p.xOld = feet.x;
        p.yo = p.yOld = feet.y;
        p.zo = p.zOld = feet.z;
        p.setYRot(yaw);
        p.yRotO = yaw;
        p.setXRot(0);
        p.xRotO = 0;
        p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = yaw;
        // the cape trails behind as far as the actor walks fast, as the actor renderer swings it
        double lag = Math.min(speed, 3) * 0.32, rad = Math.toRadians(yaw);
        p.xCloak = p.xCloakO = feet.x + Math.sin(rad) * lag;
        p.yCloak = p.yCloakO = feet.y;
        p.zCloak = p.zCloakO = feet.z - Math.cos(rad) * lag;

        PoseStack own = new PoseStack(); // a stack of its own: whatever goes wrong in there stays in there
        own.last().pose().set(ps.last().pose());
        own.last().normal().set(ps.last().normal());
        own.translate(0, -HIPS, 0);
        own.mulPose(Axis.YP.rotationDegrees(yaw - 180)); // the player renderer turns the body by itself
        EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
        boolean boxes = d.shouldRenderHitBoxes();
        d.setRenderShadow(false); // the actor renderer draws none either
        d.setRenderHitBoxes(false);
        pose = v;
        try {
            d.render(p, 0, 0, 0, yaw, cinematicarrival.client.ClientEvents.partialTick(), own, buffers, light);
        } catch (RuntimeException e) {
            LogUtils.getLogger().error("[cinematic_beginning] could not draw the hero with the Figura avatar, drawing the skin instead", e);
            failed = true;
        } finally {
            pose = null;
            d.setRenderShadow(true);
            d.setRenderHitBoxes(boxes);
        }
    }

    public static boolean isDrawing(Entity e) { return pose != null && e == current; }
}
//?}
