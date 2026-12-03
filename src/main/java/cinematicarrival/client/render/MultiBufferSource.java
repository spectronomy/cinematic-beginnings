package cinematicarrival.client.render;

//? if >=26.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/^*
 * Minecraft's MultiBufferSource, for 26.2 and later, which have none: the mod's drawing code (written against a buffer
 * source on every version; the build points it here) writes its vertices here, and endBatch hands them to the
 * frame as custom geometry, one node per render type, each batch drawn after the one before.
 ^/
public interface MultiBufferSource {
    VertexConsumer getBuffer(net.minecraft.client.renderer.rendertype.RenderType type);

    final class BufferSource implements MultiBufferSource {
        private final SubmitNodeCollector nodes;
        private final Map<net.minecraft.client.renderer.rendertype.RenderType, Recorder> open = new LinkedHashMap<>();
        private int order;

        public BufferSource(SubmitNodeCollector nodes) { this.nodes = nodes; }

        @Override public VertexConsumer getBuffer(net.minecraft.client.renderer.rendertype.RenderType type) { return open.computeIfAbsent(type, t -> new Recorder()); }

        public void endBatch() {
            if (open.isEmpty()) return;
            var batch = nodes.order(order++);
            PoseStack none = new PoseStack(); // the vertices are already where they go
            for (var e : open.entrySet()) {
                Recorder r = e.getValue();
                batch.submitCustomGeometry(none, e.getKey(), (pose, vc) -> r.replay(vc));
            }
            open.clear();
        }
    }

    /^* The calls made on a vertex consumer, made again on another later. ^/
    final class Recorder implements VertexConsumer {
        private final List<java.util.function.Consumer<VertexConsumer>> calls = new ArrayList<>();

        void replay(VertexConsumer vc) { for (var c : calls) c.accept(vc); }

        @Override public VertexConsumer addVertex(float x, float y, float z) { calls.add(vc -> vc.addVertex(x, y, z)); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { calls.add(vc -> vc.setColor(r, g, b, a)); return this; }
        @Override public VertexConsumer setColor(int argb) { calls.add(vc -> vc.setColor(argb)); return this; }
        @Override public VertexConsumer setUv(float u, float v) { calls.add(vc -> vc.setUv(u, v)); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { calls.add(vc -> vc.setUv1(u, v)); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { calls.add(vc -> vc.setUv2(u, v)); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { calls.add(vc -> vc.setNormal(x, y, z)); return this; }
        @Override public VertexConsumer setLineWidth(float w) { calls.add(vc -> vc.setLineWidth(w)); return this; }
        //? if >=26.3 {
        /^@Override public VertexConsumer setUv3(float u, float v) { calls.add(vc -> vc.setUv3(u, v)); return this; }
        ^///?}
    }
}
*///?}
