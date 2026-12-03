package cinematicarrival.client;

import cinematicarrival.client.render.SkinEyes;
import dev.isxander.yacl3.api.Controller;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.utils.Dimension;
import dev.isxander.yacl3.gui.AbstractWidget;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The settings' eye picker (a YACL option, in the settings screen like every other): the player's own face, big, where
 * a click marks a pixel as eye (left button, drag to paint) or clears it (right button), and the same face beside it
 * blinking over what is marked, as the hero will. The value is the marked pixels of the current skin (Config.EYES).
 */
final class EyePicker implements Controller<String> {
    private static final int CELL = 11, HEIGHT = 8 * CELL + 26;

    private final Option<String> option;

    EyePicker(Option<String> option) { this.option = option; }

    /** The skin the player has now (in a world or at the title screen). */
    static ResourceLocation skin() {
        Minecraft mc = Minecraft.getInstance();
        //? if >=1.21.11 {
        /*if (mc.player != null) return mc.player.getSkin().body().texturePath();
        if (ownSkin == null) ownSkin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
        return ownSkin.get().body().texturePath();
        *///?} elif >=1.21 {
        return (mc.player != null ? mc.player.getSkin() : mc.getSkinManager().getInsecureSkin(mc.getGameProfile())).texture();
        //?} else
        /*return mc.player != null ? mc.player.getSkinTextureLocation() : mc.getSkinManager().getInsecureSkinLocation(mc.getUser().getGameProfile());*/
    }

    //? if >=1.21.11
    /*private static java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> ownSkin;*/

    static String get() { return Long.toHexString(Config.eyeMask(skin())); }

    static void set(String hex) { Config.EYES.set(Config.withEyeMask(Config.EYES.get(), skin(), parse(hex))); }

    static long parse(String hex) {
        try { return Long.parseUnsignedLong(hex, 16); } catch (NumberFormatException e) { return 0; }
    }

    @Override public Option<String> option() { return option; }

    @Override public Component formatValue() { return Component.literal(Long.bitCount(parse(option.pendingValue())) + ""); }

    @Override public AbstractWidget provideWidget(YACLScreen screen, Dimension<Integer> dim) { return new Widget(dim); }

    private final class Widget extends AbstractWidget {
        private boolean focused;
        /** While a button is held over the face: true paints eye pixels, false clears them; null when not painting. */
        private Boolean painting;

        Widget(Dimension<Integer> dim) { super(dim.withHeight(HEIGHT)); }

        @Override public void setDimension(Dimension<Integer> dim) { super.setDimension(dim.withHeight(HEIGHT)); }

        private int gridX() { return getDimension().x() + 4; }

        private int gridY() { return getDimension().y() + 18; }

        /** The face pixel (y * 8 + x) under the mouse, -1 when it is not over the face. */
        private int cellAt(double mx, double my) {
            int x = Mth.floor((mx - gridX()) / CELL), y = Mth.floor((my - gridY()) / CELL);
            return x < 0 || y < 0 || x > 7 || y > 7 ? -1 : y * 8 + x;
        }

        private void paint(double mx, double my) {
            int c = cellAt(mx, my);
            if (c < 0 || painting == null) return;
            long mask = parse(option.pendingValue()), next = painting ? mask | 1L << c : mask & ~(1L << c);
            if (next != mask) option.requestSet(Long.toHexString(next));
        }

        private boolean press(double mx, double my, int button) {
            if (cellAt(mx, my) < 0 || (button != 0 && button != 1)) return false;
            painting = button == 0;
            paint(mx, my);
            playDownSound();
            return true;
        }

        private boolean release() {
            boolean was = painting != null;
            painting = null;
            return was;
        }

        //? if >=1.21.11 {
        /*@Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean twice) { return press(e.x(), e.y(), e.button()); }

        @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) { paint(e.x(), e.y()); return painting != null; }

        @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) { return release(); }
        *///?} else {
        @Override public boolean mouseClicked(double mx, double my, int button) { return press(mx, my, button); }

        @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) { paint(mx, my); return painting != null; }

        @Override public boolean mouseReleased(double mx, double my, int button) { return release(); }
        //?}

        @Override
        //? if >=26.1 {
        /*public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float delta) {
        *///?} else
        public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            var d = getDimension();
            g.drawString(textRenderer, option.name(), d.x() + 4, d.y() + 5, 0xFFFFFFFF, true);
            SkinEyes.Face face = SkinEyes.face(skin());
            int gx = gridX(), gy = gridY(), px = gx + 8 * CELL + 14;
            if (face == null) {
                g.drawString(textRenderer, Component.translatable("cinematic_beginning.settings.eyes.no_skin"), gx, gy + 4, 0xFFA0A0A0, false);
                return;
            }
            long mask = parse(option.pendingValue());
            // the face to click on: one square per pixel, a hair apart, the marked ones framed
            g.fill(gx - 2, gy - 2, gx + 8 * CELL + 1, gy + 8 * CELL + 1, 0xFF101010);
            int hover = cellAt(mouseX, mouseY);
            for (int y = 0; y < 8; y++)
                for (int x = 0; x < 8; x++) {
                    int x0 = gx + x * CELL, y0 = gy + y * CELL;
                    pixel(g, face, x, y, x0, y0, CELL - 1);
                    boolean on = (mask >>> (y * 8 + x) & 1) != 0;
                    if (on) frame(g, x0, y0, CELL - 1, 0xFFFFD84A);
                    else if (y * 8 + x == hover) frame(g, x0, y0, CELL - 1, 0xA0FFFFFF);
                }
            // the face as the hero will have it, blinking over the marked pixels (every 2.4 s, like the film's blinks)
            g.fill(px - 2, gy - 2, px + 8 * CELL + 2, gy + 8 * CELL + 2, 0xFF101010);
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) pixel(g, face, x, y, px + x * CELL, gy + y * CELL, CELL);
            SkinEyes.Eyes eyes = SkinEyes.marked(skin(), mask);
            if (eyes != null) {
                float k = (Util.getMillis() % 2400) / 2400f * 12; // 0..12: closed during 0..1, open the rest
                float closed = k < 1 ? Mth.sin(k * Mth.PI) : 0;
                for (int x = 0; x < 8; x++) {
                    if (eyes.colTop()[x] < 0 || closed <= 0.01f) continue;
                    int u = eyes.srcU()[x], v = eyes.srcV()[x] - 8;
                    int abgr = u >= 40 ? face.hat()[v][u - 40] : face.base()[v][u - 8];
                    int top = gy + eyes.colTop()[x] * CELL, h = Math.round(closed * (eyes.colBottom()[x] - eyes.colTop()[x] + 1) * CELL);
                    g.fill(px + x * CELL, top, px + (x + 1) * CELL, top + h, argb(abgr) | 0xFF000000);
                }
            }
            // how to use it, beside the faces
            int tx = px + 8 * CELL + 10, w = d.x() + d.width() - tx - 4;
            if (w > 40) {
                int ty = gy;
                for (var line : textRenderer.split(Component.translatable("cinematic_beginning.settings.eyes.hint"), w)) {
                    g.drawString(textRenderer, line, tx, ty, 0xFFC0C0C0, false);
                    ty += 10;
                }
            }
        }

        private void pixel(GuiGraphics g, SkinEyes.Face face, int x, int y, int x0, int y0, int size) {
            g.fill(x0, y0, x0 + size, y0 + size, argb(face.base()[y][x]) | 0xFF000000);
            int hat = face.hat()[y][x];
            if ((hat >>> 24) > 0) g.fill(x0, y0, x0 + size, y0 + size, argb(hat));
        }

        private void frame(GuiGraphics g, int x0, int y0, int size, int color) {
            g.fill(x0, y0, x0 + size, y0 + 1, color);
            g.fill(x0, y0 + size - 1, x0 + size, y0 + size, color);
            g.fill(x0, y0, x0 + 1, y0 + size, color);
            g.fill(x0 + size - 1, y0, x0 + size, y0 + size, color);
        }

        @Override public void setFocused(boolean f) { focused = f; }

        @Override public boolean isFocused() { return focused; }

        @Override public boolean canReset() { return true; }
    }

    /** An image's ABGR as the GUI's ARGB. */
    private static int argb(int abgr) { return abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF; }
}
