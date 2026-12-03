package cinematicarrival.client.render;

import cinematicarrival.client.anim.Track;
import cinematicarrival.client.scene.Env;
import cinematicarrival.client.scene.Film;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * A rift in space, drawn as a grid of pixels like everything else in the game. It tears open as a thin bright
 * seam that widens into a jagged oval; inside, a deep swirl with a few twinkling stars; the rim flickers in pale
 * cyan. It closes by collapsing back to the seam, a last spark, and shards of light that drift off and fade.
 */
public final class Rift implements Film.Prop {
    private static final float CELL = 1 / 8f, HALF_W = 0.75f, HEIGHT = 2.5f;
    /** Plain white, tinted per cell: an ordinary emissive entity layer, so shader packs draw it like any glowing thing. */
    private static final net.minecraft.resources.ResourceLocation WHITE = cinematicarrival.CinematicArrival.id("textures/misc/white.png");
    /** Swirl colours from the depth outward, then the rim's, for each colour the settings offer. */
    private static final int[][][] PALETTES = {
            {{0x0A0C24, 0x121A3E, 0x1C2A5E, 0x24467C, 0x2F7895, 0x47B4BD}, {0xFFFFFF, 0xD6FBFF, 0x8FEFFF, 0x5FD0F0}}, // blue
            {{0x12061E, 0x220A38, 0x3A1060, 0x5A1C8A, 0x8A3CC0, 0xC07CF0}, {0xFFFFFF, 0xF2DCFF, 0xD49CFF, 0xA860F0}}, // purple
            {{0x04140A, 0x082A14, 0x0E4422, 0x166836, 0x2A9A50, 0x62D88A}, {0xFFFFFF, 0xDDFFE6, 0x9CF5B4, 0x58D884}}, // green
            {{0x1C0404, 0x3A0A08, 0x5E140E, 0x8A2414, 0xC2441E, 0xF08A3C}, {0xFFFFFF, 0xFFE2CC, 0xFFB080, 0xFF7A40}}, // red
            {{0x1A1204, 0x33240A, 0x5A3E10, 0x86621A, 0xC09A2E, 0xF0D66A}, {0xFFFFFF, 0xFFF6D0, 0xFFE490, 0xF8C850}}, // gold
            {{0x1E0614, 0x3A0A28, 0x601440, 0x8C2262, 0xC24A92, 0xF08CC8}, {0xFFFFFF, 0xFFE0F2, 0xFFA8DA, 0xF070B8}}, // pink
            {{0x041A18, 0x08302C, 0x0E4C46, 0x147068, 0x22A094, 0x5CDCCC}, {0xFFFFFF, 0xDCFFF8, 0x96F5E6, 0x4CDCC8}}, // aqua
            {{0x1C2026, 0x343C46, 0x56606C, 0x8290A0, 0xB4C2D0, 0xE6EEF6}, {0xFFFFFF, 0xF4FAFF, 0xDCE8F4, 0xC0D4E8}}, // frost
            {{0x020204, 0x06060E, 0x0C0A1C, 0x161230, 0x221C48, 0x342A68}, {0xFFFFFF, 0xE6DCFF, 0xB8A4F8, 0x9C88E8}}, // void, like the End
    };
    /** How many colours there are to choose from (RANDOM picks one of them). */
    public static final int PALETTE_COUNT = PALETTES.length;
    private final int[] DEEP, RIM;

    private final Env env;
    private final Vec3 base; // anchor relative, on the ground, centre
    private final float yaw;
    /** 0 closed .. 1 fully open. */
    public final Track open = new Track(0);
    /** Moment it finished closing (for the farewell sparks). */
    public float closedAt = Float.MAX_VALUE;

    /** palette: index into the settings' portal colours (Config.PortalColor, in that order). */
    public Rift(Env env, Vec3 base, float yaw, int palette) {
        this.env = env; this.base = base; this.yaw = yaw;
        DEEP = PALETTES[palette][0];
        RIM = PALETTES[palette][1];
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, Vec3 cam, float t) {
        float o = open.at(t);
        float since = t - closedAt;
        if (o <= 0.002f && (since < 0 || since > 1.4f)) return;
        Vec3 w = env.world(base);
        ps.pushPose();
        ps.translate(w.x - cam.x, w.y - cam.y, w.z - cam.z);
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
        draw(ps.last().pose(), buffers, t, o, since, true);
        ps.popPose();
    }

    /**
     * For the settings: the rift alone, open and breathing, standing on (x, y) of the screen and px pixels tall,
     * drawn exactly as in the film.
     */
    public static void preview(net.minecraft.client.gui.GuiGraphics g, int palette, float x, float y, float px, float t) {
        float s = px / HEIGHT, open = 0.93f + 0.07f * Mth.sin(t * 1.6f);
        Rift rift = new Rift(null, Vec3.ZERO, 0, palette);
        //? if >=1.21.11 {
        /*// into a texture of its own (Gui3D), big enough for the rim's glow and the drifting shards
        int x0 = (int) Math.floor(x - s * 1.4f), y0 = (int) Math.floor(y - s * (HEIGHT + 0.8f)), x1 = (int) Math.ceil(x + s * 1.4f), y1 = (int) Math.ceil(y + s * 0.5f);
        Gui3D.draw(g, x0, y0, x1, y1, (ps, buffers) -> {
            ps.translate(x - x0, y - y0, 0);
            ps.scale(s, -s, s);
            turn(ps, t);
            rift.draw(ps.last().pose(), buffers, t, open, -1, false);
        });
        *///?} else {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 120);
        ps.scale(s, -s, s);
        turn(ps, t);
        rift.draw(ps.last().pose(), g.bufferSource(), t, open, -1, false);
        g.flush();
        ps.popPose();
        //?}
    }

    /**
     * The preview's rift as it stands in the world, turning slowly and seen a little from above, so its depth (the
     * shards drifting round it, the glow in front of the swirl) shows; the GUI has no perspective, only this turn.
     */
    private static void turn(PoseStack ps, float t) {
        ps.translate(0, HEIGHT / 2, 0);
        ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(12));
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(Mth.sin(t * 0.45f) * 35));
        ps.translate(0, -HEIGHT / 2, 0);
    }

    /**
     * The rift standing at the origin of m, o open (0..1), since seconds after it closed (negative: not yet); backing:
     * in the world (not in the settings' preview, where the y flip would turn the backing to the front).
     */
    private void draw(Matrix4f m, MultiBufferSource buffers, float t, float o, float since, boolean backing) {
        // passes (asking the buffer source for another render type ends the previous one's buffer): 0 the swirl,
        // opaque, unlit and writing depth (the beacon beam's layer; the emissive entity layer writes no depth, and water,
        // drawn after entities, then showed through the whole rift); 1 its glow; -1 a plain lit backing a hair behind
        // the swirl and drawn first. Some shader packs (Bliss) add beacon beams as light only, which left just the rim
        // of the rift: there the backing keeps it solid, everywhere else the swirl covers it
        for (int pass = backing ? -1 : 0; pass < 2; pass++) {
        VertexConsumer vc = buffers.getBuffer(pass < 0 ? RenderType.entitySolid(WHITE) : pass == 0 ? RenderType.beaconBeam(WHITE, false) : RenderType.lightning());
        boolean solidPass = pass <= 0, glowPass = pass > 0;
        float face = pass < 0 ? 0.002f : 0.01f;

        float hOpen = Math.min(1, o * 2.4f), wOpen = Mth.clamp(o * 1.35f - 0.18f, 0, 1);
        wOpen = wOpen * wOpen * (3 - 2 * wOpen);
        int cols = Math.round(HALF_W * 2 / CELL), rows = Math.round(HEIGHT / CELL);
        int tick = (int) (t * 12);
        if (o > 0.002f) {
            for (int i = 0; i < cols; i++) {
                for (int j = 0; j < rows; j++) {
                    float x = -HALF_W + (i + 0.5f) * CELL, y = (j + 0.5f) * CELL;
                    float ny = (y - HEIGHT / 2) / (HEIGHT / 2 * hOpen);
                    if (Math.abs(ny) > 1) continue;
                    boolean seam = Math.abs(x) < CELL * 0.6f;
                    float nx = wOpen < 0.02f ? (seam ? 0 : 9) : x / (HALF_W * wOpen);
                    // jagged edge: a slowly shifting threshold per cell
                    float jag = (hash(i, j, tick / 3) - 0.5f) * 0.16f + Mth.sin(t * 2.1f + j * 0.7f) * 0.04f;
                    float e = Mth.sqrt(nx * nx + ny * ny) + jag;
                    if (e > 1 && !(seam && Math.abs(ny) < 1)) continue;
                    int color;
                    float alpha;
                    if (e > 0.8f || wOpen < 0.15f) { // rim and the seam: pale, flickering
                        color = RIM[(int) (hash(i, j, tick) * RIM.length)];
                        alpha = 1;
                        if (glowPass) cell(vc, m, x, y, 0, CELL * 1.9f, color, 0.22f);
                    } else {
                        float ang = (float) Math.atan2(ny, nx) / Mth.TWO_PI;
                        float swirl = Mth.frac(ang * 2 + e * 1.6f - t * 0.32f);
                        float depth = Mth.clamp(e * 1.25f, 0, 1);
                        int k = Mth.clamp((int) ((depth * 0.7f + swirl * 0.45f) * DEEP.length), 0, DEEP.length - 1);
                        color = DEEP[k];
                        alpha = 0.94f;
                        float star = hash(i * 7 + 3, j * 13 + 1, 0);
                        if (star < 0.05f && Mth.sin(t * 3 + star * 400) > 0.3f) { color = 0xFFFFFF; alpha = 1; }
                    }
                    if (solidPass) solid(vc, m, x, y, -face, CELL, color, alpha, true); // the layer culls: a face each way
                    if (solidPass) solid(vc, m, x, y, face, CELL, color, alpha, false);
                }
            }
            // drifting shards around the rim while open
            for (int s = 0; s < 14; s++) {
                float ph = Mth.frac(t * 0.35f + s / 14f);
                float ang = s * 2.4f + t * 0.4f;
                float rx = Mth.cos(ang) * HALF_W * wOpen * (1 + ph * 0.35f), ry = HEIGHT / 2 + Mth.sin(ang) * HEIGHT / 2 * hOpen * (1 + ph * 0.2f);
                if (glowPass) cell(vc, m, rx, ry, 0.05f + ph * 0.15f, CELL * 0.8f, RIM[s % RIM.length], (1 - ph) * 0.6f * o);
            }
        }
        // closing spark: a point of light, then shards flying apart and fading
        if (since >= 0 && since < 1.4f) {
            float k = since / 1.4f;
            if (since < 0.25f) if (glowPass) cell(vc, m, 0, HEIGHT / 2, 0, CELL * (3 - since * 8), 0xFFFFFF, 1 - since * 3);
            for (int s = 0; s < 22; s++) {
                float a = s * 2.399f, sp = 0.6f + hash(s, 1, 0) * 1.2f;
                float d = sp * (1 - (1 - k) * (1 - k)) * 1.3f;
                if (glowPass) cell(vc, m, Mth.cos(a) * d * 0.7f, HEIGHT / 2 + Mth.sin(a) * d, (hash(s, 2, 0) - 0.5f) * d, CELL * 0.7f, RIM[s % RIM.length], (1 - k) * 0.85f);
            }
        }
        if (pass < 0 && buffers instanceof MultiBufferSource.BufferSource bs) bs.endBatch(); // the backing goes first
        }
    }

    /** A cell of the swirl: plain white tinted, full bright, facing +z, or -z when back (the layer culls back faces). */
    private static void solid(VertexConsumer vc, Matrix4f m, float x, float y, float z, float size, int rgb, float alpha, boolean back) {
        float h = size / 2;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, a = (int) (Mth.clamp(alpha, 0, 1) * 255);
        float[][] corners = back ? new float[][]{{x - h, y - h}, {x - h, y + h}, {x + h, y + h}, {x + h, y - h}}
                : new float[][]{{x - h, y - h}, {x + h, y - h}, {x + h, y + h}, {x - h, y + h}};
        for (float[] c : corners)
            Verts.entity(vc, m, c[0], c[1], z, r, g, b, a, 0.5f, 0.5f, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                    LightTexture.FULL_BRIGHT, 0, 0, back ? -1 : 1);
    }

    private static void cell(VertexConsumer vc, Matrix4f m, float x, float y, float z, float size, int rgb, float alpha) {
        float h = size / 2;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, a = (int) (Mth.clamp(alpha, 0, 1) * 255);
        Verts.color(vc, m, x - h, y - h, z, r, g, b, a);
        Verts.color(vc, m, x + h, y - h, z, r, g, b, a);
        Verts.color(vc, m, x + h, y + h, z, r, g, b, a);
        Verts.color(vc, m, x - h, y + h, z, r, g, b, a);
    }

    static float hash(int a, int b, int c) {
        int h = a * 73856093 ^ b * 19349663 ^ c * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65536f;
    }
}
