package cinematicarrival.client.render;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;

/** Figura, when it is installed: does the player wear an avatar? Asked by reflection, since Figura is optional. */
final class Figura {
    private static final boolean LOADED = ModList.get().isLoaded("figura");
    private static Method avatarOf;
    private static Field data;
    private static boolean unfamiliar;

    static boolean dresses(UUID player) {
        if (!LOADED) return false;
        if (unfamiliar) return true; // the player renderer shows whatever this Figura does
        try {
            if (avatarOf == null) {
                avatarOf = Class.forName("org.figuramc.figura.avatar.AvatarManager").getMethod("getAvatarForPlayer", UUID.class);
                data = Class.forName("org.figuramc.figura.avatar.Avatar").getField("nbt");
            }
            Object avatar = avatarOf.invoke(null, player);
            return avatar != null && data.get(avatar) != null;
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("[cinematic_beginning] unfamiliar Figura, the hero is drawn by the player renderer", e);
            unfamiliar = true;
            return true;
        }
    }

    private Figura() {}
}
