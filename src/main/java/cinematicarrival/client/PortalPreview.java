package cinematicarrival.client;

import cinematicarrival.client.render.Rift;
import dev.isxander.yacl3.gui.image.ImageRenderer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The settings' look at a portal colour: only the rift itself, in 3D, breathing exactly as it does in the film. The
 * random colour walks through all of them. YACL draws it above the option's description.
 */
final class PortalPreview implements ImageRenderer {
    private final Config.PortalColor colour;

    PortalPreview(Config.PortalColor colour) { this.colour = colour; }

    @Override
    public int render(GuiGraphics g, int x, int y, int width, float tickDelta) {
        int tall = Math.round(width * 0.8f);
        float now = (Util.getMillis() % 3_600_000L) / 1000f;
        Rift.preview(g, colour == Config.PortalColor.RANDOM ? (int) (now / 1.8f) % Rift.PALETTE_COUNT : colour.ordinal(), x + width / 2f, y + tall - 4, tall * 0.78f, now);
        return tall;
    }

    @Override
    public void close() {}
}
