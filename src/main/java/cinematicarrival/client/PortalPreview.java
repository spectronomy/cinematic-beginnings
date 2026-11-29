package cinematicarrival.client;

import cinematicarrival.client.render.Rift;
import dev.isxander.yacl3.gui.image.ImageRenderer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * The settings' look at a portal colour: a small night scene in big pixels, a strip of grass lit by the rift, which
 * stands on it breathing exactly as it does in the film. The random colour walks through all of them. YACL draws it
 * above the option's description.
 */
final class PortalPreview implements ImageRenderer {
    private static final int[] GRASS = {0xFF4E8B2E, 0xFF5E9E36, 0xFF457F29}, DIRT = {0xFF6B4A2E, 0xFF5A3D25, 0xFF7A5536};
    private final Config.PortalColor colour;

    PortalPreview(Config.PortalColor colour) { this.colour = colour; }

    @Override
    public int render(GuiGraphics g, int x, int y, int width, float tickDelta) {
        int h = Math.round(width * 0.6f);
        float t = (Util.getMillis() % 3_600_000L) / 1000f;
        int palette = colour == Config.PortalColor.RANDOM ? (int) (t / 1.8f) % Rift.PALETTE_COUNT : colour.ordinal();
        int glow = Rift.glow(palette) & 0xFFFFFF;
        int px = Math.max(2, width / 40); // one pixel of the little scene
        int ground = y + h - px * 4;

        g.fillGradient(x, y, x + width, ground, 0xFF060914, 0xFF161C36); // night, lighter toward the horizon
        for (int i = 0; i < 24; i++) { // stars, each twinkling at its own pace
            int sx = x + (int) (hash(i, 1) * (width - px)), sy = y + (int) (hash(i, 2) * (ground - y - px * 6));
            int a = (int) (90 + 120 * (0.5f + 0.5f * Mth.sin(t * (1 + hash(i, 3) * 2) + i)));
            g.fill(sx, sy, sx + px / 2 + 1, sy + px / 2 + 1, a << 24 | 0xE8ECFF);
        }
        g.fillGradient(x, ground - h / 2, x + width, ground, glow, 0x38 << 24 | glow); // the rift's light in the air

        int cx = x + width / 2;
        for (int bx = x, col = 0; bx < x + width; bx += px, col++) {
            int w = Math.min(px, x + width - bx);
            float lit = Mth.clamp(1 - Math.abs(bx + px / 2f - cx) / (width * 0.32f), 0, 1); // brighter near the rift
            for (int row = 0; row < 4; row++) {
                int c = row == 0 ? GRASS[(int) (hash(col, 7) * 3)] : DIRT[(int) (hash(col, row + 8) * 3)];
                g.fill(bx, ground + row * px, bx + w, ground + (row + 1) * px, c);
            }
            if (lit > 0) g.fill(bx, ground, bx + w, ground + px, (int) (lit * lit * 110) << 24 | glow);
            if (hash(col, 20) < 0.3f) g.fill(bx, ground - px, bx + w, ground, GRASS[2]); // a tuft
        }

        Rift.preview(g, palette, cx, ground, h * 0.74f, t);
        g.renderOutline(x, y, width, h, 0x50FFFFFF);
        return h;
    }

    @Override
    public void close() {}

    private static float hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65536f;
    }
}
