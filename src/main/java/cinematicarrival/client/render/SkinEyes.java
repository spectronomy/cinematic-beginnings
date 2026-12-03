package cinematicarrival.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Where a skin's eyes are, so blinking closes the eyes and not the eyebrows. The face (with its hat layer on top)
 * is read from the loaded skin texture: eyes are the rows where both halves of the face have whites. The lid of each
 * column is painted with that column's skin colour from above the eye, or the face's main skin colour where an
 * eyebrow or hair sits there instead. No whites found (glasses, solid-colour eyes, a mask): no blinking at all.
 * A skin made for Entity Texture Features that draws its own closed eyes blinks with those instead (blink).
 */
public final class SkinEyes {
    /**
     * The eyes in the 8x8 face: their rows (top..bottom), each column's own rows (colTop..colBottom, -1 for no lid in
     * that column), whether they are drawn on the hat layer, and the texel each lid column copies.
     */
    public record Eyes(int top, int bottom, int[] colTop, int[] colBottom, boolean onHat, int[] srcU, int[] srcV, int texSize) {}

    /** The face as the skin draws it, ABGR: its base layer and its hat layer (8x8 each). */
    public record Face(int[][] base, int[][] hat, int texSize) {
        /** The colour seen at (x, y): the hat where it covers the face. */
        public int seen(int x, int y) { return (hat[y][x] >>> 24) > 128 ? hat[y][x] : base[y][x]; }
    }

    /** The skin with its own closed eyes, and half-closed ones if it has them (else null). */
    public record Blink(ResourceLocation closed, ResourceLocation half) {}

    private record Found(Eyes eyes, Blink blink, Face face) {}

    private static final Map<ResourceLocation, Found> CACHE = new HashMap<>();
    private static final Eyes NONE = new Eyes(-1, -1, null, null, false, null, null, 64);
    private static ResourceLocation lastSkin;
    private static long lastMask;
    private static Eyes lastEyes;

    /**
     * Null when this skin should not blink, or blinks with its own closed eyes (blink). Render thread only (reads the
     * texture back from the GPU once per skin).
     */
    public static Eyes of(ResourceLocation skin) {
        // the eyes the player marked on this skin in the settings (Config.EYES); none marked: no blinking
        return marked(skin, cinematicarrival.client.Config.eyeMask(skin));
    }

    /** The eyes from the face pixels marked in mask (bit y * 8 + x), null for none. Render thread only. */
    public static Eyes marked(ResourceLocation skin, long mask) {
        if (mask == 0) return null;
        if (skin.equals(lastSkin) && mask == lastMask) return lastEyes;
        Face f = face(skin);
        lastSkin = skin;
        lastMask = mask;
        return lastEyes = f == null ? null : fromMask(f, mask);
    }

    /** The eyes found by looking for whites in the face, null for none. Render thread only. */
    public static Eyes auto(ResourceLocation skin) { return found(skin).eyes(); }

    /** The skin's face pixels, null when the skin cannot be read. Render thread only. */
    public static Face face(ResourceLocation skin) { return found(skin).face(); }

    /** The skin's own blink frames (a skin made for Entity Texture Features), null for none. Render thread only. */
    public static Blink blink(ResourceLocation skin) { return found(skin).blink(); }

    private static Found found(ResourceLocation skin) { return CACHE.computeIfAbsent(skin, SkinEyes::find); }

    public static void reset() {
        lastSkin = null;
        var textures = Minecraft.getInstance().getTextureManager();
        for (Found f : CACHE.values())
            if (f.blink() != null) {
                textures.release(f.blink().closed());
                if (f.blink().half() != null) textures.release(f.blink().half());
            }
        CACHE.clear();
    }

    private static Found find(ResourceLocation skin) {
        try (NativeImage img = pixels(skin)) {
            int w = img == null ? 0 : img.getWidth(), h = img == null ? 0 : img.getHeight();
            if (w < 64 || h < 32 || w % 64 != 0) return new Found(null, null, null);
            Face face = read(img, w / 64);
            NativeImage[] own = etfBlink(img, w / 64);
            if (own != null) return new Found(null, register(skin, own), face);
            Eyes e = analyse(img, w / 64);
            return new Found(e == NONE ? null : e, null, face);
        } catch (Exception ex) {
            return new Found(null, null, null);
        }
    }

    /** The loaded skin's pixels, in an image of the caller's; null when there are none. */
    private static NativeImage pixels(ResourceLocation skin) throws java.io.IOException {
        var tex = Minecraft.getInstance().getTextureManager().getTexture(skin);
        //? if >=1.21.11 {
        /*// no reading back from the GPU any more: a downloaded skin keeps its pixels, a built-in one is a resource
        if (tex instanceof net.minecraft.client.renderer.texture.DynamicTexture d && d.getPixels() != null) {
            NativeImage copy = new NativeImage(d.getPixels().getWidth(), d.getPixels().getHeight(), false);
            copy.copyFrom(d.getPixels());
            return copy;
        }
        var resource = Minecraft.getInstance().getResourceManager().getResource(skin);
        if (resource.isEmpty()) return null;
        try (var in = resource.get().open()) { return NativeImage.read(in); }
        *///?} else {
        com.mojang.blaze3d.systems.RenderSystem.bindTexture(tex.getId());
        int w = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
        int h = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
        if (w <= 0 || h <= 0) return null;
        NativeImage img = new NativeImage(w, h, false);
        img.downloadTexture(0, false);
        return img;
        //?}
    }

    /**
     * The blink frames a skin made for Entity Texture Features declares, pasted onto the face the way ETF pastes them:
     * {closed, half-closed or null}, or null when the skin declares none. ETF's marker is a pattern of reds, greens
     * and blues at x 0-3, y 16-19; the blink type is the colour at (52,16) and the top eye row (1-8) the colour at
     * (52,19). Types 1 and 2 swap the whole face (and hat) for the faces drawn in the head's unused corners; types 3,
     * 4 and 5 lay 1, 2 or 4 closed rows (drawn at x 12-19, y 16-19; half-closed 4 rows at x 36-43) over the eye rows.
     * k: texels per skin pixel. Never draws over anything the skin does not declare.
     */
    public static NativeImage[] etfBlink(NativeImage img, int k) {
        int[][] marker = {{1, 16, 0xFF0000FF}, {0, 16, 0xFF00007F}, {0, 17, 0xFF0000FF}, {2, 16, 0xFF00FF00}, {3, 16, 0xFF007F00},
                {3, 17, 0xFF00FF00}, {0, 18, 0xFFFF0000}, {0, 19, 0xFF7F0000}, {1, 19, 0xFFFF0000}}; // ABGR, as getPixelRGBA reads them
        for (int[] m : marker) if (Verts.abgr(img, m[0] * k, m[1] * k) != m[2]) return null;
        int type = etfNumber(Verts.abgr(img, 52 * k, 16 * k)), row = etfNumber(Verts.abgr(img, 52 * k, 19 * k));
        return switch (type) {
            case 1 -> new NativeImage[]{face(img, k, 0, 32), null};
            case 2 -> new NativeImage[]{face(img, k, 0, 32), face(img, k, 24, 56)};
            case 3 -> row >= 1 && row <= 8 ? new NativeImage[]{rows(img, k, 12, 16, 1, row), null} : null;
            case 4 -> row >= 1 && row <= 7 ? new NativeImage[]{rows(img, k, 12, 16, 2, row), rows(img, k, 12, 18, 2, row)} : null;
            case 5 -> row >= 1 && row <= 5 ? new NativeImage[]{rows(img, k, 12, 16, 4, row), rows(img, k, 36, 16, 4, row)} : null;
            default -> null;
        };
    }

    /** ETF's numbered colours (its skin guide's colour chart), 0 for any other. */
    private static int etfNumber(int abgr) {
        return switch (abgr) {
            case 0xFFFF00FF -> 1; case 0xFFFFFF00 -> 2; case 0xFF0000FF -> 3; case 0xFF00FF00 -> 4;
            case 0xFF00407F -> 5; case 0xFFFF0000 -> 6; case 0xFF007FFF -> 7; case 0xFF22FFFF -> 8;
            default -> 0;
        };
    }

    /** The skin with the 8x8 face at (baseU, 0) on the face and the one at (hatU, 0) on the hat's face. */
    private static NativeImage face(NativeImage skin, int k, int baseU, int hatU) {
        NativeImage out = copy(skin);
        paste(skin, out, baseU, 0, 8, 8, 8, 8, k);
        paste(skin, out, hatU, 0, 8, 8, 40, 8, k);
        return out;
    }

    /** The skin with the 8 x n block at (u, v) laid over the face from its row `row` (1 = top) down. */
    private static NativeImage rows(NativeImage skin, int k, int u, int v, int n, int row) {
        NativeImage out = copy(skin);
        paste(skin, out, u, v, 8, n, 8, 8 + row - 1, k);
        return out;
    }

    private static NativeImage copy(NativeImage skin) {
        NativeImage out = new NativeImage(skin.getWidth(), skin.getHeight(), true);
        out.copyFrom(skin);
        return out;
    }

    private static void paste(NativeImage from, NativeImage to, int u, int v, int w, int h, int x, int y, int k) {
        for (int j = 0; j < h * k; j++)
            for (int i = 0; i < w * k; i++) to.setPixelRGBA(x * k + i, y * k + j, Verts.abgr(from, u * k + i, v * k + j));
    }

    private static Blink register(ResourceLocation skin, NativeImage[] frames) {
        var textures = Minecraft.getInstance().getTextureManager();
        String name = "etf_blink/" + Integer.toHexString(skin.hashCode());
        ResourceLocation closed = cinematicarrival.CinematicArrival.id(name + "_closed"), half = null;
        textures.register(closed, Verts.texture(frames[0]));
        if (frames[1] != null) {
            half = cinematicarrival.CinematicArrival.id(name + "_half");
            textures.register(half, Verts.texture(frames[1]));
        }
        return new Blink(closed, half);
    }

    /** The 8x8 face and hat face of the skin, k: texels per skin pixel. */
    private static Face read(NativeImage img, int k) {
        int[][] base = new int[8][8], hat = new int[8][8];
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++) {
                base[y][x] = Verts.abgr(img, (8 + x) * k, (8 + y) * k); // ABGR
                hat[y][x] = Verts.abgr(img, (40 + x) * k, (8 + y) * k);
            }
        return new Face(base, hat, 64 * k);
    }

    /** The lids over the marked pixels: each column closes over its own marked rows, the gaps between them included. */
    public static Eyes fromMask(Face f, long mask) {
        int[] colTop = new int[8], colBottom = new int[8];
        int onHat = 0, top = 8, bottom = -1;
        for (int x = 0; x < 8; x++) {
            colTop[x] = colBottom[x] = -1;
            for (int y = 0; y < 8; y++) {
                if ((mask >>> (y * 8 + x) & 1) == 0) continue;
                if (colTop[x] < 0) colTop[x] = y;
                colBottom[x] = y;
                onHat += (f.hat()[y][x] >>> 24) > 128 ? 1 : -1;
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
            }
        }
        if (bottom < 0) return null;
        return lids(f, top, bottom, colTop, colBottom, onHat > 0, mask);
    }

    /** k: texels per skin pixel (1 for ordinary 64x64 skins). */
    public static Eyes analyse(NativeImage img, int k) {
        Face f = read(img, k);
        int[][] base = f.base(), hat = f.hat(), face = new int[8][8];
        boolean[][] fromHat = new boolean[8][8];
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++) {
                fromHat[y][x] = (hat[y][x] >>> 24) > 128;
                face[y][x] = fromHat[y][x] ? hat[y][x] : base[y][x];
            }
        int skin = mainSkin(base);

        // eye rows: whites in both halves of the face, below the hairline and above the mouth
        int top = -1, bottom = -1;
        for (int y = 2; y <= 6; y++) {
            int left = 0, right = 0;
            for (int x = 0; x < 8; x++)
                if (white(face[y][x]) && dist(face[y][x], skin) > 40) { if (x < 4) left++; else right++; }
            if (left > 0 && right > 0) {
                if (top < 0) top = y;
                bottom = y;
            } else if (top >= 0) break;
        }
        if (top < 0 || bottom - top > 1) return NONE; // nothing that reads as eyes, or a whole white band

        int hatVotes = 0;
        for (int x = 0; x < 8; x++) if (fromHat[top][x]) hatVotes++;
        int[] colTop = new int[8], colBottom = new int[8];
        java.util.Arrays.fill(colTop, top);
        java.util.Arrays.fill(colBottom, bottom);
        return lids(f, top, bottom, colTop, colBottom, hatVotes >= 4, 0);
    }

    /**
     * Each lid column copies a skin texel: straight above its eye if that is skin (and not itself marked as eye),
     * else the closest skin texel in the face.
     */
    private static Eyes lids(Face f, int top, int bottom, int[] colTop, int[] colBottom, boolean onHat, long mask) {
        int skin = mainSkin(f.base());
        int[][] layer = onHat ? f.hat() : f.base();
        int layerU = onHat ? 40 : 8;
        int[] srcU = new int[8], srcV = new int[8];
        int[] any = closestTexel(layer, skin);
        for (int x = 0; x < 8; x++) {
            int y = (colTop[x] >= 0 ? colTop[x] : top) - 1;
            while (y >= 0 && (dist(layer[y][x], skin) > 45 || (mask >>> (y * 8 + x) & 1) != 0)) y--;
            if (y >= 0 && (layer[y][x] >>> 24) > 128) { srcU[x] = layerU + x; srcV[x] = 8 + y; }
            else { srcU[x] = layerU + any[0]; srcV[x] = 8 + any[1]; }
        }
        return new Eyes(top, bottom, colTop, colBottom, onHat, srcU, srcV, f.texSize());
    }

    /** The commonest colour of the lower face (cheeks, chin), coarsely bucketed so shading noise does not split it. */
    private static int mainSkin(int[][] f) {
        Map<Integer, int[]> buckets = new HashMap<>();
        for (int y = 3; y < 8; y++)
            for (int x = 0; x < 8; x++) {
                int c = f[y][x];
                if ((c >>> 24) < 128) continue;
                int key = ((c >> 4) & 0xF) << 8 | ((c >> 12) & 0xF) << 4 | ((c >> 20) & 0xF);
                buckets.computeIfAbsent(key, kk -> new int[]{0, c})[0]++;
            }
        return buckets.values().stream().max((a, b) -> a[0] - b[0]).map(v -> v[1]).orElse(0xFF7FA0C8);
    }

    private static int[] closestTexel(int[][] f, int skin) {
        int[] best = {0, 7};
        int bd = Integer.MAX_VALUE;
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++) {
                if ((f[y][x] >>> 24) < 128) continue;
                int d = dist(f[y][x], skin);
                if (d < bd) { bd = d; best = new int[]{x, y}; }
            }
        return best;
    }

    private static boolean white(int c) {
        int r = c & 255, g = c >> 8 & 255, b = c >> 16 & 255;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        return (c >>> 24) > 128 && max > 170 && max - min < 70;
    }

    private static int dist(int a, int b) {
        return Math.abs((a & 255) - (b & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a >> 16 & 255) - (b >> 16 & 255));
    }

    private SkinEyes() {}
}
