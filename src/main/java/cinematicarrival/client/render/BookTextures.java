package cinematicarrival.client.render;

import cinematicarrival.CinematicArrival;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * The vanilla book (the one on lecterns and enchanting tables) with our pages: its texture, from whatever resource
 * pack is loaded, is enlarged with sharp pixels and the open pages and turning sheets receive our page art.
 * Nothing of the vanilla texture is shipped; it is read at run time.
 */
public final class BookTextures {
    /** Open page faces of the vanilla book model, in its 64x32 texture: the reader's left page and right page. */
    private static final int LEFT_U = 13, RIGHT_U = 7, PAGE_V = 11, PAGE_W = 5, PAGE_H = 8;
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();

    /** Each spread/turn has its own atlas, including the two different sides of the moving sheet. */
    public static ResourceLocation book(String name, ResourceLocation left, ResourceLocation right,
                                        ResourceLocation back, ResourceLocation front) {
        return MADE.computeIfAbsent(name, n -> make(n, left, right, back, front));
    }

    public static void reset() {
        for (ResourceLocation id : MADE.values())
            if (id.getNamespace().equals(CinematicArrival.ID)) Minecraft.getInstance().getTextureManager().release(id);
        MADE.clear();
    }

    private static ResourceLocation make(String name, ResourceLocation left, ResourceLocation right,
                                         ResourceLocation back, ResourceLocation front) {
        var rm = Minecraft.getInstance().getResourceManager();
        ResourceLocation vanilla = EnchantTableRenderer.BOOK_LOCATION.texture().withPrefix("textures/").withSuffix(".png");
        try (var stream = rm.open(vanilla); NativeImage base = NativeImage.read(stream)) {
            int s = Math.max(1, 1024 / base.getWidth()); // 16 texels per model pixel for the paintings
            NativeImage big = new NativeImage(base.getWidth() * s, base.getHeight() * s, true);
            for (int y = 0; y < big.getHeight(); y++)
                for (int x = 0; x < big.getWidth(); x++) big.setPixelRGBA(x, y, base.getPixelRGBA(x / s, y / s));
            int unit = big.getWidth() / 64; // texels per model pixel
            paste(big, rm, left, LEFT_U * unit, PAGE_V * unit, PAGE_W * unit, PAGE_H * unit);
            paste(big, rm, right, RIGHT_U * unit, PAGE_V * unit, PAGE_W * unit, PAGE_H * unit);
            // BookModel's stacks are one pixel thick (V=10+1), but a turning sheet is only
            // 0.005 thick (V=10+0.005). Using PAGE_V here shifts its drawing by a full model
            // pixel, so the illustration jumps vertically when the sheet joins the left stack.
            paste(big, rm, back, 24 * unit, 10 * unit, PAGE_W * unit, PAGE_H * unit);
            paste(big, rm, front, 29 * unit, 10 * unit, PAGE_W * unit, PAGE_H * unit);
            ResourceLocation id = CinematicArrival.id("dynamic/book_" + name);
            DynamicTexture texture = new DynamicTexture(big);
            texture.setFilter(false, false);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            return id;
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("[cinematic_beginning] could not paint the book pages, using the vanilla texture", e);
            return vanilla; // the plain vanilla book is better than nothing
        }
    }

    /** Our page art scaled (sharp) onto a w x h area at (x, y). */
    private static void paste(NativeImage into, net.minecraft.server.packs.resources.ResourceManager rm, ResourceLocation art, int x, int y, int w, int h) throws Exception {
        try (var stream = rm.open(art); NativeImage page = NativeImage.read(stream)) {
            for (int j = 0; j < h; j++)
                for (int i = 0; i < w; i++) // the model's open page shows its texture turned half round: the art goes in that way
                    into.setPixelRGBA(x + w - 1 - i, y + h - 1 - j, page.getPixelRGBA(i * page.getWidth() / w, j * page.getHeight() / h));
        }
    }

    private BookTextures() {}
}
