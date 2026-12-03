package cinematicarrival.client;

import cinematicarrival.client.scene.Film;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

import java.util.List;

/** Everything drawn over the picture: eyelids, fades, letterbox bars, subtitles, the skip hint. */
final class HudOverlay {
    static void render(GuiGraphics g, float partial) {
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        Film f = FilmManager.film;
        if (f != null) {
            float t = f.time(partial);
            for (Film.Overlay o : f.overlays) o.render(g, t, w, h);
            lids(g, f.lids.at(t), w, h);
            black(g, Math.max(f.black.at(t), f.transitionDark), w, h);
            float bar = Config.LETTERBOX.get() ? f.bars.at(t) : 0;
            int barH = Math.round(h * 0.115f * bar);
            if (barH > 0) {
                g.fill(0, 0, w, barH, 0xFF000000);
                g.fill(0, h - barH, w, h, 0xFF000000);
            }
            if (Config.SUBTITLES.get()) subtitles(g, mc.font, f, t, w, h, Math.max(barH, Math.round(h * 0.115f)));
            skipHint(g, mc.font, f, t, w, h, barH);
        }
        black(g, FilmManager.extraBlack(), w, h);
        loading(g, w, h);
    }

    /** A long wait for the world behind the black screen still shows life: three slow dots, bottom right. */
    private static void loading(GuiGraphics g, int w, int h) {
        long ms = FilmManager.waitingFor();
        if (ms < 1500) return;
        float in = Mth.clamp((ms - 1500) / 800f, 0, 1);
        for (int i = 0; i < 3; i++) {
            float pulse = 0.5f + 0.5f * Mth.sin(ms / 300f - i * 0.8f);
            int a = (int) (in * (40 + 120 * pulse)), x = w - 26 + i * 7, y = h - 16;
            g.fill(x, y, x + 3, y + 3, a << 24 | 0xFFFFFF);
        }
    }

    private static void black(GuiGraphics g, float a, int w, int h) {
        if (a > 0.003f) g.fill(0, 0, w, h, (int) (Mth.clamp(a, 0, 1) * 255) << 24);
    }

    /** Eyelids: soft-edged dark bands closing from top and bottom, slightly curved in at the corners. */
    private static void lids(GuiGraphics g, float closed, int w, int h) {
        if (closed <= 0.003f) return;
        if (closed >= 0.999f) { g.fill(0, 0, w, h, 0xFF000000); return; }
        int edge = Math.max(12, h / 7);
        int reach = Math.round((h / 2f + edge) * closed);
        g.fill(0, 0, w, Math.max(0, reach - edge), 0xFF000000);
        g.fillGradient(0, Math.max(0, reach - edge), w, reach, 0xFF000000, 0x00000000);
        g.fill(0, h - Math.max(0, reach - edge), w, h, 0xFF000000);
        g.fillGradient(0, h - reach, w, h - Math.max(0, reach - edge), 0x00000000, 0xFF000000);
        // the corners close first, like the curve of an eye
        int corner = Math.round(w * 0.22f * closed);
        int a = (int) (Mth.clamp(closed * 1.6f, 0, 1) * 200);
        g.fillGradient(0, 0, corner, h, a << 24, 0);
        for (int i = 0; i < corner; i += 2) { // left and right vignette, cheap gradient by columns
            int ca = (int) (a * (1 - i / (float) corner));
            g.fill(i, 0, i + 2, h, ca << 24);
            g.fill(w - i - 2, 0, w - i, h, ca << 24);
        }
    }

    /**
     * The dialogue's look, for resource packs to restyle (docs/ADDONS.md): a box behind each line, the GUI sprites
     * dialogue/line and dialogue/narrator (nine-slice, empty by default), and a font of its own, dialogue (the default
     * font until a pack replaces it).
     */
    private static final net.minecraft.resources.ResourceLocation LINE_BOX = cinematicarrival.CinematicArrival.id("dialogue/line"),
            NARRATOR_BOX = cinematicarrival.CinematicArrival.id("dialogue/narrator");
    //? if >=1.21.11 {
    /*private static final Style DIALOGUE = Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(cinematicarrival.CinematicArrival.id("dialogue")));
    *///?} else
    private static final Style DIALOGUE = Style.EMPTY.withFont(cinematicarrival.CinematicArrival.id("dialogue"));

    /** White captions, centred in the lower bar with a quiet fade at each end. */
    private static void subtitles(GuiGraphics g, Font font, Film f, float t, int w, int h, int barH) {
        for (Film.Line line : f.lines) {
            if (t < line.t0() || t > line.t1()) continue;
            float in = Mth.clamp((t - line.t0()) / 0.35f, 0, 1), out = Mth.clamp((line.t1() - t) / 0.45f, 0, 1);
            float alpha = Math.min(in, out);
            if (alpha < 0.02f) continue;
            String full = line.text().getString();
            float scale = h > 300 ? 1.25f : 1;
            List<Component> rows = font.getSplitter().splitLines(full, (int) (w * 0.7f / scale), DIALOGUE).stream()
                    .map(r -> (Component) Component.literal(r.getString()).withStyle(DIALOGUE)).toList();
            float y = h - barH / 2f - rows.size() * 5.5f * scale + (1 - in) * 3;
            //? if >=1.21.11 {
            /*g.pose().pushMatrix();
            g.pose().translate(w / 2f, y);
            g.pose().scale(scale, scale);
            *///?} else {
            g.pose().pushPose();
            g.pose().translate(w / 2f, y, 0);
            g.pose().scale(scale, scale, 1);
            //?}
            int a = Math.max(4, (int) (alpha * 255)) << 24, widest = 0;
            for (Component row : rows) widest = Math.max(widest, font.width(row));
            // a faint grey backdrop, so the words read over a bright sky without the cinema bars
            if (Config.SUBTITLE_BACKGROUND.get())
                g.fill(-widest / 2 - 5, -3, widest / 2 + 5, rows.size() * 11, (int) (alpha * 140) << 24 | 0x2A2A2A);
            box(g, line.narrator() ? NARRATOR_BOX : LINE_BOX, -widest / 2 - 8, -5, widest + 16, rows.size() * 11 + 8, alpha);
            for (int i = 0; i < rows.size(); i++)
                g.drawString(font, rows.get(i), -font.width(rows.get(i)) / 2, i * 11, 0xFFFFFF | a, true);
            //? if >=1.21.11 {
            /*g.pose().popMatrix();
            *///?} else
            g.pose().popPose();
        }
    }

    private static void skipHint(GuiGraphics g, Font font, Film f, float t, int w, int h, int barH) {
        float hold = FilmManager.skipProgress();
        float a = hold > 0 ? 1 : (Config.SKIP_HINT.get() ? Mth.clamp(Math.min(t - 1.5f, 6.5f - t), 0, 1) * 0.55f : 0);
        if (a <= 0.02f || f.handoffProgress(t) > 0) return;
        Component hint = Component.translatable("cinematic_beginning.skip", Minecraft.getInstance().options.keyJump.getTranslatedKeyMessage());
        int tw = font.width(hint);
        int x = w - tw - 14, y = barH > 12 ? h - barH / 2 - 4 : h - 16;
        int alpha = (int) (a * 255) << 24;
        g.drawString(font, hint, x, y, 0xC8C8C8 | alpha, false);
        if (hold > 0) {
            int bw = Math.round(tw * hold);
            g.fill(x, y + 10, x + tw, y + 11, 0x40FFFFFF);
            g.fill(x, y + 10, x + bw, y + 11, 0xE0FFFFFF);
        }
    }

    private HudOverlay() {}

    /** The dialogue box: a GUI sprite (docs/ADDONS.md), empty unless a resource pack draws one. */
    private static void box(GuiGraphics g, net.minecraft.resources.ResourceLocation sprite, int x, int y, int w, int h, float alpha) {
        //? if >=1.21.11 {
        /*g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, sprite, x, y, w, h, net.minecraft.util.ARGB.white(alpha));
        *///?} else {
        g.setColor(1, 1, 1, alpha);
        boxSprite(g, sprite, x, y, w, h);
        g.setColor(1, 1, 1, 1);
        //?}
    }

    //? if <1.21.11 {
    private static void boxSprite(GuiGraphics g, net.minecraft.resources.ResourceLocation sprite, int x, int y, int w, int h) {
        //? if >=1.21 {
        g.blitSprite(sprite, x, y, w, h);
        //?} else {
        /*// 1.20 has no GUI sprites: the same file, nine-sliced as its .png.mcmeta says (else stretched), like 1.21 draws it
        Box b = BOXES.computeIfAbsent(sprite, HudOverlay::load).orElse(null);
        if (b == null) return;
        if (b.border() < 0) { g.blit(b.tex(), x, y, w, h, 0, 0, 1, 1, 1, 1); return; }
        int e = b.border(), W = b.w(), H = b.h();
        int[][] cols = {{x, e, 0, e}, {x + e, w - 2 * e, e, W - 2 * e}, {x + w - e, e, W - e, e}};
        int[][] rows = {{y, e, 0, e}, {y + e, h - 2 * e, e, H - 2 * e}, {y + h - e, e, H - e, e}};
        for (int[] c : cols) for (int[] r : rows) // corners as they are, edges and middle tiled
            for (int dx = 0; c[3] > 0 && dx < c[1]; dx += c[3])
                for (int dy = 0; r[3] > 0 && dy < r[1]; dy += r[3]) {
                    int cw = Math.min(c[3], c[1] - dx), ch = Math.min(r[3], r[1] - dy);
                    g.blit(b.tex(), c[0] + dx, r[0] + dy, cw, ch, c[2], r[2], cw, ch, W, H);
                }
        *///?}
    }
    //?}

    //? if <1.21 {
    /*private record Box(net.minecraft.resources.ResourceLocation tex, int w, int h, int border) {}

    private static final java.util.Map<net.minecraft.resources.ResourceLocation, java.util.Optional<Box>> BOXES = new java.util.HashMap<>();

    private static java.util.Optional<Box> load(net.minecraft.resources.ResourceLocation sprite) {
        var tex = sprite.withPath(p -> "textures/gui/sprites/" + p + ".png");
        var rm = Minecraft.getInstance().getResourceManager();
        if (rm.getResource(tex).isEmpty()) return java.util.Optional.empty();
        try (var in = rm.getResource(tex.withSuffix(".mcmeta")).orElseThrow().openAsReader()) {
            var s = com.google.gson.JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("gui").getAsJsonObject("scaling");
            if ("nine_slice".equals(s.get("type").getAsString()))
                return java.util.Optional.of(new Box(tex, s.get("width").getAsInt(), s.get("height").getAsInt(), s.get("border").getAsInt()));
        } catch (Exception ignored) { } // no (readable) nine-slice: stretched
        return java.util.Optional.of(new Box(tex, 1, 1, -1));
    }
    *///?}

    /** Resources reloaded: a resource pack may have brought other dialogue boxes. */
    static void reset() {
        //? if <1.21
        /*BOXES.clear();*/
    }
}
