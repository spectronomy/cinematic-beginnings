package cinematicarrival.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;

/** Vertices and models, written once for Minecraft 1.21 (builder setters, ARGB ints) and 1.20 (chained calls, float colours). */
public final class Verts {
    /** A full entity vertex: position through m, colour, texture, overlay, light and a normal as given. */
    public static void entity(VertexConsumer vc, Matrix4f m, float x, float y, float z, int r, int g, int b, int a,
                              float u, float v, int overlay, int light, float nx, float ny, float nz) {
        //? if >=1.21 {
        vc.addVertex(m, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
        //?} else
        /*vc.vertex(m, x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();*/
    }

    /** A plain coloured vertex. */
    public static void color(VertexConsumer vc, Matrix4f m, float x, float y, float z, int r, int g, int b, int a) {
        //? if >=1.21 {
        vc.addVertex(m, x, y, z).setColor(r, g, b, a);
        //?} else
        /*vc.vertex(m, x, y, z).color(r, g, b, a).endVertex();*/
    }

    /** A textured, coloured vertex (POSITION_TEX_COLOR); m may be null for a position already on screen. */
    public static void texColor(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, float r, float g, float b, float a) {
        //? if >=1.21 {
        (m == null ? vc.addVertex(x, y, z) : vc.addVertex(m, x, y, z)).setUv(u, v).setColor(r, g, b, a);
        //?} else
        /*(m == null ? vc.vertex(x, y, z) : vc.vertex(m, x, y, z)).uv(u, v).color(r, g, b, a).endVertex();*/
    }

    //? if <1.21.11 {
    /** Quads of POSITION_TEX_COLOR, drawn by draw (1.21.11 draws only through render types). */
    public static BufferBuilder begin() {
        //? if >=1.21 {
        return com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR);
        //?} else {
        /*BufferBuilder b = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR);
        return b;
        *///?}
    }

    /** Draws what begin started with the current shader; nothing when no vertex was added. */
    public static void draw(BufferBuilder b) {
        //? if >=1.21 {
        var mesh = b.build();
        if (mesh != null) com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        //?} else
        /*com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(b.end());*/
    }
    //?}

    /** A pixel of an image as ABGR (what 1.21.1 calls RGBA), on every version. */
    public static int abgr(NativeImage img, int x, int y) {
        //? if >=1.21.11 {
        /*return net.minecraft.util.ARGB.toABGR(img.getPixel(x, y));
        *///?} else
        return img.getPixelRGBA(x, y);
    }

    /** A texture of the image (which it then owns), with sharp pixels however far it is enlarged. */
    public static net.minecraft.client.renderer.texture.DynamicTexture texture(NativeImage img) {
        //? if >=1.21.11 {
        /*return new net.minecraft.client.renderer.texture.DynamicTexture(() -> "cinematic_beginning", img) {{
            sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getRepeat(com.mojang.blaze3d.textures.FilterMode.NEAREST);
        }};
        *///?} else {
        var t = new net.minecraft.client.renderer.texture.DynamicTexture(img);
        t.setFilter(false, false);
        return t;
        //?}
    }

    public static void model(Model model, PoseStack ps, VertexConsumer vc, int light, int overlay, int argb) {
        //? if >=1.21 {
        model.renderToBuffer(ps, vc, light, overlay, argb);
        //?} else
        /*model.renderToBuffer(ps, vc, light, overlay, (argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);*/
    }

    public static void part(ModelPart part, PoseStack ps, VertexConsumer vc, int light, int overlay, int argb) {
        //? if >=1.21 {
        part.render(ps, vc, light, overlay, argb);
        //?} else
        /*part.render(ps, vc, light, overlay, (argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);*/
    }

    /**
     * Buffers that always get unit normals, so a lit GUI 3D scene (the book on its lectern) after an uneven scale is lit
     * the same on every loader and version: vanilla 1.21 normalizes them, NeoForge's block models and 1.20 do not
     * (darker, or too bright and flat).
     */
    public static net.minecraft.client.renderer.MultiBufferSource normalized(net.minecraft.client.renderer.MultiBufferSource buffers) {
        return type -> new Normalizing(buffers.getBuffer(type));
    }

    private record Normalizing(VertexConsumer vc) implements VertexConsumer {
        //? if >=1.21 {
        @Override public VertexConsumer addVertex(float x, float y, float z) { vc.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { vc.setColor(r, g, b, a); return this; }
        @Override public VertexConsumer setUv(float u, float v) { vc.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { vc.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { vc.setUv2(u, v); return this; }
        //? if >=1.21.11 {
        /*@Override public VertexConsumer setColor(int argb) { vc.setColor(argb); return this; }
        @Override public VertexConsumer setLineWidth(float width) { vc.setLineWidth(width); return this; }
        //? if >=26.3 {
        /^@Override public VertexConsumer setUv3(float u, float v) { vc.setUv3(u, v); return this; }
        ^///?}
        *///?}
        @Override public VertexConsumer setNormal(float x, float y, float z) {
            float l = (float) Math.sqrt(x * x + y * y + z * z);
            if (l > 1e-6f) { x /= l; y /= l; z /= l; }
            vc.setNormal(x, y, z);
            return this;
        }
        //?} else {
        /*@Override public VertexConsumer vertex(double x, double y, double z) { vc.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { vc.color(r, g, b, a); return this; }
        @Override public VertexConsumer uv(float u, float v) { vc.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { vc.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { vc.uv2(u, v); return this; }
        @Override public void endVertex() { vc.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { vc.defaultColor(r, g, b, a); }
        @Override public void unsetDefaultColor() { vc.unsetDefaultColor(); }
        @Override public VertexConsumer normal(float x, float y, float z) {
            float l = (float) Math.sqrt(x * x + y * y + z * z);
            if (l > 1e-6f) { x /= l; y /= l; z /= l; }
            vc.normal(x, y, z);
            return this;
        }
        *///?}
    }

    private Verts() {}
}
