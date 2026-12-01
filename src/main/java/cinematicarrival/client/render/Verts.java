package cinematicarrival.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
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

    /** Quads of POSITION_TEX_COLOR, drawn by draw. */
    public static BufferBuilder begin() {
        //? if >=1.21 {
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        //?} else {
        /*BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        return b;
        *///?}
    }

    /** Draws what begin started with the current shader; nothing when no vertex was added. */
    public static void draw(BufferBuilder b) {
        //? if >=1.21 {
        var mesh = b.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        //?} else
        /*BufferUploader.drawWithShader(b.end());*/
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
     * The buffers as 1.21 fills them after an uneven scale: unit normals. 1.20 leaves them scaled, and anything lit
     * (the book, the lectern) then comes out too bright and flat.
     */
    public static net.minecraft.client.renderer.MultiBufferSource normalized(net.minecraft.client.renderer.MultiBufferSource buffers) {
        //? if >=1.21 {
        return buffers;
        //?} else
        /*return type -> new Normalizing(buffers.getBuffer(type));*/
    }

    //? if <1.21 {
    /*private record Normalizing(VertexConsumer vc) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) { vc.vertex(x, y, z); return this; }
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
    }
    *///?}

    private Verts() {}
}
