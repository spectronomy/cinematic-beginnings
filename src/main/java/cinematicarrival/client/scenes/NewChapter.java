package cinematicarrival.client.scenes;

import cinematicarrival.CinematicArrival;
import cinematicarrival.client.anim.Actor;
import cinematicarrival.client.anim.Ease;
import cinematicarrival.client.anim.P;
import cinematicarrival.client.render.BookTextures;
import cinematicarrival.client.render.BookSequence;
import cinematicarrival.client.scene.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
//? if >=1.21.11 {
/*import net.minecraft.client.model.object.book.BookModel;
*///?} else
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

/**
 * A New Chapter. In a dim library, a book lies closed on a lectern; letters drift to it from the shelves as at an
 * enchanting table. It opens, two pages turn, and on the right page is a picture of a world. The view sinks into
 * the picture until it is all there is, and the picture becomes the real world, seen from behind the hero. The
 * world's name comes up as a chapter title. The book is the vanilla lectern book; only its pages are ours.
 */
public final class NewChapter implements Scene {
    private static final float FADE_IN = 0.5f, OPEN = 2.0f, OPEN_DUR = 1.8f, FLIP1 = 4.4f, FLIP2 = 5.85f, TURN_DUR = 1.1f,
            ZOOM = 7.6f, ZOOM_END = 12.2f, INK_FADE = 12.3f, INK_DUR = 1.6f, TITLE = 13.0f;
    private static final ResourceLocation WORLD = CinematicArrival.id("textures/gui/page_world.png");
    private static final ResourceLocation GLOW = CinematicArrival.id("textures/gui/glow.png");
    private static final ResourceLocation SHELF = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/bookshelf.png");
    private static final ResourceLocation PLANKS = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/oak_planks.png");
    /** The picture on the right page, in page-art texels (40x64 page) and in the book model's page pixels (5x8). */
    private static final float PIC_U0 = 4, PIC_V0 = 5, PIC_U1 = 36, PIC_V1 = 29;

    @Override public String id() { return "newchapter"; }

    @Override
    public int suitability(Env env) { return 3; }

    @Override
    public void build(Film f) {
        //? if <1.21.11 {
        for (BookSequence.Page page : BookSequence.Page.values())
            Minecraft.getInstance().getTextureManager().getTexture(pageTexture(page)).setFilter(false, false);
        //?}
        // Decode and upload the five atlases before film time starts, so turns cannot hitch on texture IO.
        for (BookSequence.Frame frame : BookSequence.FRAMES) bookTexture(frame);
        Env env = f.env;
        Actor a = f.actor;
        var r = f.rnd;
        f.finalYaw = env.scenicYaw(r);
        f.music = Sfx.music(env);
        f.musicAt = 1.2f;
        f.black.set(0); // the library draws its own darkness
        a.start(P.YAW, f.finalYaw).start(P.BREATH, 1.1f);

        // the real world waiting behind the page: over the hero's shoulder toward the view, the hero in the lower third
        boolean side = r.nextBoolean();
        Vec3 head = a.head(0).subtract(env.anchor);
        Vec3 ahead = head.add(Env.dir(f.finalYaw).scale(7)).add(0, 0.6, 0);
        Vec3 cam0 = Cams.aroundSeeing(env, head, ahead, f.finalYaw + 180 + (side ? 16 : -16), Cams.shuffled(r, 0, 10, -10, 22, -22), 3.8, 0.35);
        Vec3 cam1 = cam0.add(head.subtract(cam0).scale(0.25));
        f.shot(0, TITLE + 3.6f).from(cam0).to(cam1).look(head.lerp(ahead, 0.25).add(0, 0.25, 0)).lookTo(head.lerp(ahead, 0.25).add(0, -0.25, 0))
                .move(Ease.IN_OUT).fov(60, 54).shake(0.2f);

        f.sound(OPEN - 0.1f, SoundEvents.BOOK_PUT, head, 0.5f, 0.8f);
        f.sound(OPEN + 0.2f, SoundEvents.BOOK_PAGE_TURN, head, 0.9f, 0.7f); // the cover
        f.sound(FLIP1 + 0.2f, SoundEvents.BOOK_PAGE_TURN, head, 0.7f, 1.0f);
        f.sound(FLIP2 + 0.2f, SoundEvents.BOOK_PAGE_TURN, head, 0.6f, 1.15f);
        for (float s = 1.2f; s < ZOOM; s += 1.1f + r.nextFloat()) f.sound(s, SoundEvents.ENCHANTMENT_TABLE_USE, head, 0.08f, 1.4f + r.nextFloat() * 0.4f);
        f.say(FLIP2 + 1.0f, "chapter", 2, true);
        f.sound(ZOOM + 0.6f, SoundEvents.ELYTRA_FLYING, head, 0.05f, 0.7f);
        for (int i = 0; i < 3; i++) f.sound(INK_FADE + i * 0.35f, SoundEvents.AMETHYST_BLOCK_CHIME, head.add(0, 1, 0), 0.7f, 1.0f + i * 0.2f);
        long seed = r.nextLong();
        f.overlays.add((g, t, w, h) -> library(g, t, w, h, seed));
        f.overlays.add(NewChapter::title);

        // once in the world: breathe it in, a look around, then play
        float t = ZOOM_END + 0.2f;
        a.to(t, 1.2f, Ease.IN_OUT, P.BREATH, 2.0f, P.SHRUG, 0.8f);
        a.to(t + 1.4f, 1.2f, Ease.IN_OUT, P.BREATH, 1.0f, P.SHRUG, 0);
        float looked = Moves.lookAround(f, t + 0.6f, f.finalYaw, false);
        Moves.ending(f, Math.max(looked, TITLE + 3.6f), 1.2f);
        Sfx.ambience(f, ZOOM, f.duration);
    }

    // ------------------------------------------------------------------ the library

    private static ModelPart bookRoot;
    private static BookModel bookModel;

    public static void reset() { bookModel = null; bookRoot = null; }

    /**
     * How far the book opens: the vanilla model turns each cover by 1.25 x this about the spine, so this lays both
     * halves flat (90 degrees each way). Less, and bookPose (which keeps the lower cover on the lectern) leaves the
     * other half raised: the book would lie crooked.
     */
    private static final float OPEN_FLAT = Mth.HALF_PI / 1.25f;

    /** Lectern, book, shelves and floor, seen through a slowly moving camera that ends up inside the picture. */
    private static void library(GuiGraphics g, float t, int w, int h, long seed) {
        float zoom = Ease.IN_OUT.apply(Mth.clamp((t - ZOOM) / (ZOOM_END - ZOOM), 0, 1));
        float ink = 1 - Ease.IN_OUT.apply(Mth.clamp((t - INK_FADE) / INK_DUR, 0, 1));
        if (ink <= 0) return;
        if (zoom >= 1) { // the picture fills the screen: from here on it is a flat picture that fades into the world
            flatPicture(g, w, h, ink);
            return;
        }
        if (bookModel == null) {
            bookRoot = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BOOK);
            bookModel = new BookModel(bookRoot);
        }
        float open = OPEN_FLAT * Ease.IN_OUT.apply(Mth.clamp((t - OPEN) / OPEN_DUR, 0, 1));
        float flip1 = Ease.IN_OUT.apply(Mth.clamp((t - FLIP1) / TURN_DUR, 0, 1));
        float flip2 = Ease.IN_OUT.apply(Mth.clamp((t - FLIP2) / TURN_DUR, 0, 1));
        //? if >=26.1 {
        /*bookModel.setupAnim(BookModel.State.forAnimation(0, flip1, flip2, open));
        *///?} elif >=1.21.11 {
        /*bookModel.setupAnim(new BookModel.State(0, flip1, flip2, open));
        *///?} else
        bookModel.setupAnim(0, flip1, flip2, open);
        turnSheet(bookRoot.getChild("flip_page1"), flip1);
        turnSheet(bookRoot.getChild("flip_page2"), flip2);

        // where the picture is once the book is open: the view ends looking straight at it
        var ps = new com.mojang.blaze3d.vertex.PoseStack();
        bookPose(ps, OPEN_FLAT);
        bookRoot.getChild("left_pages").translateAndRotate(ps);
        Matrix4f page = ps.last().pose();
        Vector3f centre = page.transformPosition(new Vector3f(2.5f / 16, (4 - (PIC_V0 + PIC_V1) / 16) / 16, 0.011f / 16));
        Vector3f n = page.transformDirection(new Vector3f(0, 0, 1)).normalize();
        Vector3f up = page.transformDirection(new Vector3f(0, 1, 0)).normalize();
        Vector3f right = new Vector3f(up).cross(n).normalize();
        Quaternionf face = new Quaternionf().setFromNormalized(new Matrix3f(right.x, up.x, n.x, right.y, up.y, n.y, right.z, up.z, n.z));
        float picW = (PIC_U1 - PIC_U0) / 8 / 16, picH = (PIC_V1 - PIC_V0) / 8 / 16;

        // the camera: a slow push in on the lectern while the book opens, then into the picture
        float settle = Ease.IN_OUT.apply(Mth.clamp((t - 0.3f) / (FLIP1 + 0.4f), 0, 1));
        Quaternionf start = new Quaternionf().rotateX(Mth.DEG_TO_RAD * Mth.lerp(settle, 14, 34)).rotateY(Mth.DEG_TO_RAD * Mth.lerp(settle, -30, -10));
        start.rotateX(Mth.sin(t * 0.7f) * 0.006f).rotateY(Mth.sin(t * 0.5f + 1) * 0.008f); // a breath of handheld drift
        Quaternionf view = start.slerp(face, zoom, new Quaternionf());
        Vector3f lookAt = new Vector3f(0.5f, Mth.lerp(settle, 0.95f, 1.06f), 0.5f).lerp(centre, zoom);
        float s0 = h * Mth.lerp(settle, 0.42f, 1.02f) * (1 + 0.06f * Mth.clamp((t - FLIP1) / (ZOOM - FLIP1), 0, 1)), s1 = Math.max(w / picW, h / picH) * 1.06f;
        float scale = s0 * (float) Math.pow(s1 / s0, zoom);

        g.fill(0, 0, w, h, 0xFF000000);
        //? if >=1.21.11 {
        /*// into a texture of its own (Gui3D), laid over the black: the GUI draws no 3D in place any more
        Matrix4f m = new Matrix4f().translation(w / 2f, h / 2f, 0).scale(scale, -scale, 12).rotate(view).translate(-lookAt.x, -lookAt.y, -lookAt.z);
        float flat = Mth.clamp((zoom - 0.78f) / 0.2f, 0, 1);
        cinematicarrival.client.render.Gui3D.draw(g, 0, 0, w, h, (p3, all) -> {
            Matrix4f screen = new Matrix4f(p3.last().pose()); // GUI pixels: what is drawn flat on the screen
            p3.pushPose();
            p3.translate(w / 2f, h / 2f, 0); // the same steps as m, so the normals are turned exactly as on 1.21.1
            p3.scale(scale, -scale, 12);
            p3.mulPose(view);
            p3.translate(-lookAt.x, -lookAt.y, -lookAt.z);
            room(all, p3.last().pose(), t);
            all.endBatch();
            Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
            // full light, not the world's: the lightmap changes with the time of day, torch flicker, gamma and the version
            var buffers = cinematicarrival.client.render.Verts.normalized(all);
            lectern(p3.last(), buffers.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()));
            bookPose(p3, open);
            cinematicarrival.client.render.Verts.model(bookModel, p3, buffers.getBuffer(RenderType.entityCutoutNoCull(bookTexture(BookSequence.at(flip1, flip2)))),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
            p3.popPose();
            all.endBatch();
            // the picture, flat-lit, laid exactly over the page as the view arrives: no jump when it takes over the screen
            if (flat > 0) {
                Vector3f[] c = new Vector3f[4];
                float[][] corners = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
                for (int i = 0; i < 4; i++)
                    c[i] = m.transformPosition(new Vector3f(centre).add(new Vector3f(right).mul(corners[i][0] * picW / 2)).add(new Vector3f(up).mul(corners[i][1] * picH / 2)));
                quad(all, screen, c, flat);
            }
            glyphs(all, screen, m, t, seed, 1 - zoom);
        });
        *///?} else {
        g.flush();
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX); // the dark fill must not hide the room
        var pose = g.pose();
        pose.pushPose();
        pose.translate(w / 2f, h / 2f, 0);
        // GUI projection has a finite depth range. Keep the room inside it at every zoom level.
        //? if <1.21
        /*Matrix3f normalBefore = new Matrix3f(pose.last().normal());*/
        pose.scale(scale, -scale, 12);
        //? if <1.21
        /*pose.last().normal().set(normalBefore).scale(1 / scale, -1 / scale, 1 / 12f); // 1.20 garbles it: a negative scale product*/
        pose.mulPose(view);
        pose.translate(-lookAt.x, -lookAt.y, -lookAt.z);
        Matrix4f m = new Matrix4f(pose.last().pose());

        room(m, t);
        //? if >=1.21 {
        Lighting.setupFor3DItems();
        //?} else {
        /*// 1.21's GUI light: 1.20 misses its vertical flip, and the lectern and book would be lit from below
        RenderSystem.setupLevelDiffuseLighting(new Vector3f(0.2f, 1, -0.7f).normalize(), new Vector3f(-0.2f, 1, 0.7f).normalize(),
                new Matrix4f().scaling(1, -1, 1).rotateYXZ(1.0821041f, 3.2375858f, 0).rotateYXZ(-0.3926991f, 2.3561945f, 0));
        *///?}
        // full light, not the world's: the lightmap changes with the time of day, torch flicker, gamma and the version
        var buffers = cinematicarrival.client.render.Verts.normalized(g.bufferSource()); // lit like 1.21 on 1.20 too
        lectern(pose.last(), buffers.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()));
        pose.pushPose();
        bookPose(pose, open);
        ResourceLocation tex = bookTexture(BookSequence.at(flip1, flip2));
        // The GUI reflects Y and the book has almost zero-thickness covers and sheets: draw both sides.
        cinematicarrival.client.render.Verts.model(bookModel, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
        g.flush();
        pose.popPose();

        // the picture, flat-lit, laid exactly over the page as the view arrives: no jump when it takes over the screen
        float flat = Mth.clamp((zoom - 0.78f) / 0.2f, 0, 1);
        if (flat > 0) {
            Vector3f[] c = new Vector3f[4];
            float[][] corners = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
            for (int i = 0; i < 4; i++)
                c[i] = m.transformPosition(new Vector3f(centre).add(new Vector3f(right).mul(corners[i][0] * picW / 2)).add(new Vector3f(up).mul(corners[i][1] * picH / 2)));
            quad(c, flat);
        }
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        glyphs(g, m, t, seed, 1 - zoom);
        //?}
        float fade = Mth.clamp((t - FADE_IN) / 1.4f, 0, 1);
        if (fade < 1) g.fill(0, 0, w, h, (int) ((1 - fade) * 255) << 24);
    }

    /**
     * The vanilla lectern from its block model, quad by quad, lit by its face normals the way vanilla draws a block in
     * the hand: drawn here rather than by the block renderer, which NeoForge and Forge each change in their own way.
     */
    private static void lectern(com.mojang.blaze3d.vertex.PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer vc) {
        var state = Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH);
        var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        var random = net.minecraft.util.RandomSource.create(42);
        java.util.List<Direction> sides = new java.util.ArrayList<>(java.util.Arrays.asList(Direction.values()));
        sides.add(null); // the quads that face no side in particular
        //? if >=1.21.11 {
        /*random.setSeed(42);
        //? if >=26.1 {
        /^var parts = new java.util.ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();
        model.collectParts(random, parts);
        ^///?} else
        var parts = model.collectParts(random);
        for (var part : parts)
            for (Direction side : sides)
                for (var quad : part.getQuads(side)) {
                    var d = quad.direction().getUnitVec3i();
                    Vector3f n = pose.normal().transform(new Vector3f(d.getX(), d.getY(), d.getZ()));
                    for (int i = 0; i < 4; i++) {
                        var p = quad.position(i);
                        long uv = quad.packedUV(i);
                        cinematicarrival.client.render.Verts.entity(vc, pose.pose(), p.x(), p.y(), p.z(), 255, 255, 255, 255,
                                net.minecraft.client.model.geom.builders.UVPair.unpackU(uv), net.minecraft.client.model.geom.builders.UVPair.unpackV(uv),
                                OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, n.x, n.y, n.z);
                    }
                }
        *///?} else {
        for (Direction side : sides) {
            random.setSeed(42);
            for (var quad : model.getQuads(state, side, random)) {
                var d = quad.getDirection().getNormal();
                Vector3f n = pose.normal().transform(new Vector3f(d.getX(), d.getY(), d.getZ()));
                int[] v = quad.getVertices();
                int stride = v.length / 4;
                for (int i = 0; i < 4; i++) {
                    int o = i * stride;
                    cinematicarrival.client.render.Verts.entity(vc, pose.pose(), Float.intBitsToFloat(v[o]), Float.intBitsToFloat(v[o + 1]), Float.intBitsToFloat(v[o + 2]),
                            255, 255, 255, 255, Float.intBitsToFloat(v[o + 4]), Float.intBitsToFloat(v[o + 5]),
                            OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, n.x, n.y, n.z);
                }
            }
        }
        //?}
    }

    private static ResourceLocation bookTexture(BookSequence.Frame frame) {
        return BookTextures.book("chapter_" + frame.atlas(), pageTexture(frame.left()), pageTexture(frame.right()),
                pageTexture(frame.back()), pageTexture(frame.front()));
    }

    private static ResourceLocation pageTexture(BookSequence.Page page) {
        return CinematicArrival.id("textures/gui/page_" + page.id() + ".png");
    }

    /** The travelling sheet rests just outside the visible stack face at either end of its arc. */
    private static void turnSheet(ModelPart sheet, float progress) {
        sheet.visible = progress > 0 && progress < 1;
        // Local +Z is the right stack's top; local -Z is the left stack's top. The vanilla
        // leaf sits inside those faces at its endpoints, causing premature occlusion on landing.
        float normal = Mth.lerp(progress, 0.025f, -0.03f);
        sheet.x += Mth.sin(sheet.yRot) * normal;
        sheet.z = Mth.cos(sheet.yRot) * normal;
    }

    /**
     * The book's place on the lectern, as the vanilla lectern puts it (facing south, toward the camera's side). The
     * vanilla model opens both covers at once; turned about its spine by as much as it is open, one cover stays flat on
     * the lectern while the other swings over, so it lies closed first and opens like a real book.
     */
    private static void bookPose(com.mojang.blaze3d.vertex.PoseStack ps, float open) {
        ps.translate(0.5f, 1.085f, 0.5f);
        ps.mulPose(Axis.YP.rotationDegrees(-Direction.SOUTH.getClockWise().toYRot()));
        ps.mulPose(Axis.ZP.rotationDegrees(67.5f));
        ps.translate(0, -0.125f, 0);
        float angle = 1.25f * open;
        // The lower lid's pivot is one model pixel off the spine. Compensate before rotating so that
        // this lid rests on the lectern throughout opening, rather than moving through its surface, and
        // stays where the open vanilla book has it: open, the shift is zero and the book is centred.
        ps.translate(Mth.cos(angle) / 16, 0, (Mth.sin(angle) - 1) / 16);
        ps.mulPose(Axis.YP.rotation(Mth.HALF_PI - angle));
    }

    /** Floor of planks and walls of bookshelves, lit by a warm pool of light around the lectern. */
    //? if >=1.21.11 {
    /*private static void room(net.minecraft.client.renderer.MultiBufferSource buffers, Matrix4f m, float t) {
        float flicker = 0.94f + Mth.sin(t * 7.3f) * 0.02f + Mth.sin(t * 2.9f) * 0.03f;
        for (int pass = 0; pass < 2; pass++) {
            // unlit and tinted by hand: the text layer (full light) is the plain textured one that keeps depth
            VertexConsumer b = buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.text(pass == 0 ? PLANKS : SHELF));
    *///?} else {
    private static void room(Matrix4f m, float t) {
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader);
        float flicker = 0.94f + Mth.sin(t * 7.3f) * 0.02f + Mth.sin(t * 2.9f) * 0.03f;
        for (int pass = 0; pass < 2; pass++) {
            RenderSystem.setShaderTexture(0, pass == 0 ? PLANKS : SHELF);
            BufferBuilder b = cinematicarrival.client.render.Verts.begin();
    //?}
            if (pass == 0) {
                for (int x = -4; x < 5; x++) for (int z = -2; z < 5; z++) tile(b, m, flicker, x, 0, z, x + 1, 0, z, x + 1, 0, z + 1, x, 0, z + 1);
            } else {
                for (int x = -4; x < 5; x++) for (int y = 0; y < 4; y++) tile(b, m, flicker, x, y + 1, -2, x + 1, y + 1, -2, x + 1, y, -2, x, y, -2);
                for (int z = -2; z < 5; z++) for (int y = 0; y < 4; y++) tile(b, m, flicker, -4, y + 1, z + 1, -4, y + 1, z, -4, y, z, -4, y, z + 1);
            }
            //? if <1.21.11
            cinematicarrival.client.render.Verts.draw(b);
        }
        //? if <1.21.11
        RenderSystem.enableCull();
    }

    /** One block face with the warm light falling off with distance from the lectern. */
    private static void tile(VertexConsumer b, Matrix4f m, float flicker, float... p) {
        float[][] corners = new float[4][];
        float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (int i = 0; i < 4; i++) {
            float x = p[i * 3], y = p[i * 3 + 1], z = p[i * 3 + 2];
            float d = (float) Math.sqrt((x - 0.5f) * (x - 0.5f) + (y - 1.2f) * (y - 1.2f) * 1.4f + (z - 0.5f) * (z - 0.5f));
            float light = (0.06f + 0.78f * (float) Math.exp(-d * d / 6.5f)) * flicker;
            corners[i] = new float[]{x, y, z, uv[i][0], uv[i][1], Math.min(1, light * 1.08f), light * 0.86f, light * 0.64f, 1};
        }
        face(b, m, corners);
    }

    /**
     * A textured, tinted quad: corners of {x, y, z, u, v, r, g, b, a}, through m (null: already on screen). On 1.21.11
     * both faces, as its layers cull and the reflected GUI frame turns faces round.
     */
    private static void face(VertexConsumer vc, Matrix4f m, float[]... c) {
        //? if >=1.21.11 {
        /*int[] order = {0, 1, 2, 3, 3, 2, 1, 0};
        *///?} else
        int[] order = {0, 1, 2, 3};
        for (int i : order) {
            float[] v = c[i];
            //? if >=1.21.11 {
            /*(m == null ? vc.addVertex(v[0], v[1], v[2]) : vc.addVertex(m, v[0], v[1], v[2])).setColor(v[5], v[6], v[7], v[8]).setUv(v[3], v[4]).setLight(LightTexture.FULL_BRIGHT);
            *///?} else
            cinematicarrival.client.render.Verts.texColor(vc, m, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8]);
        }
    }

    /** Letters of the enchanting script drifting from the shelves to the book: the enchanting table's own particles. */
    //? if >=1.21.11 {
    /*private static void glyphs(net.minecraft.client.renderer.MultiBufferSource buffers, Matrix4f screen, Matrix4f m, float t, long seed, float alpha) {
    *///?} else
    private static void glyphs(GuiGraphics g, Matrix4f m, float t, long seed, float alpha) {
        if (alpha <= 0.01f || t > ZOOM + 1.5f) return;
        // the particle atlas belongs to the particle engine, not the model manager: ask the texture manager for it
        if (!(Minecraft.getInstance().getTextureManager().getTexture(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES)
                instanceof net.minecraft.client.renderer.texture.TextureAtlas atlas)) return;
        //? if >=1.21.11 {
        /*// over everything, as the GUI drew them
        VertexConsumer b = buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.textSeeThrough(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES));
        *///?} else {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES);
        BufferBuilder b = cinematicarrival.client.render.Verts.begin();
        Matrix4f screen = null;
        //?}
        Random r = new Random(seed);
        for (int i = 0; i < 36; i++) {
            float t0 = 0.8f + r.nextFloat() * (ZOOM - 0.6f), dur = 2.2f + r.nextFloat() * 1.4f;
            double ang = r.nextDouble() * Math.PI * 2, rad = 0.9 + r.nextDouble() * 1.1;
            Vector3f from = new Vector3f((float) (0.5 + Math.cos(ang) * rad), 0.6f + r.nextFloat() * 1.4f, (float) (0.5 + Math.sin(ang) * rad));
            char ch = (char) ('a' + r.nextInt(26));
            float k = (t - t0) / dur;
            if (k < 0 || k > 1) continue;
            float e = k * k * (3 - 2 * k);
            Vector3f to = new Vector3f(0.5f, 1.25f, 0.5f);
            Vector3f p = new Vector3f(from).lerp(to, e).add(0, Mth.sin(k * Mth.PI) * 0.6f, 0);
            Vector3f s = m.transformPosition(p);
            float a = Math.min(1, Math.min(k / 0.2f, (1 - k) / 0.25f)) * alpha;
            var sprite = atlas.getSprite(ResourceLocation.fromNamespaceAndPath("minecraft", "sga_" + ch));
            float half = 6.5f;
            face(b, screen, new float[]{s.x - half, s.y + half, 0, sprite.getU0(), sprite.getV1(), 1, 1, 1, a},
                    new float[]{s.x + half, s.y + half, 0, sprite.getU1(), sprite.getV1(), 1, 1, 1, a},
                    new float[]{s.x + half, s.y - half, 0, sprite.getU1(), sprite.getV0(), 1, 1, 1, a},
                    new float[]{s.x - half, s.y - half, 0, sprite.getU0(), sprite.getV0(), 1, 1, 1, a});
        }
        //? if <1.21.11 {
        cinematicarrival.client.render.Verts.draw(b);
        RenderSystem.enableDepthTest();
        //?}
    }

    /** The picture laid flat over four screen corners, unlit, so it matches the full-screen picture that follows. */
    //? if >=1.21.11 {
    /*private static void quad(net.minecraft.client.renderer.MultiBufferSource buffers, Matrix4f screen, Vector3f[] c, float alpha) {
        VertexConsumer b = buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.textSeeThrough(WORLD));
    *///?} else {
    private static void quad(Vector3f[] c, float alpha) {
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull(); // GUI Y points down: screen quads have the opposite winding to world faces
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, WORLD);
        BufferBuilder b = cinematicarrival.client.render.Verts.begin();
        Matrix4f screen = null;
    //?}
        float[][] uv = {{PIC_U0 / 40, PIC_V1 / 64}, {PIC_U0 / 40, PIC_V0 / 64}, {PIC_U1 / 40, PIC_V0 / 64}, {PIC_U1 / 40, PIC_V1 / 64}};
        float[][] corners = new float[4][];
        for (int i = 0; i < 4; i++) corners[i] = new float[]{c[i].x, c[i].y, 0, uv[i][0], uv[i][1], 1, 1, 1, alpha};
        face(b, screen, corners);
        //? if <1.21.11 {
        cinematicarrival.client.render.Verts.draw(b);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        //?}
    }

    /** The picture over the whole screen (cropped to fill it), fading out onto the real world. */
    private static void flatPicture(GuiGraphics g, int w, int h, float alpha) {
        float pw = PIC_U1 - PIC_U0, ph = PIC_V1 - PIC_V0, k = Math.max(w / pw, h / ph) * 1.06f;
        float x0 = (w - pw * k) / 2, y0 = (h - ph * k) / 2;
        //? if >=1.21.11 {
        /*g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().scale(k, k);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, WORLD, 0, 0, PIC_U0, PIC_V0, (int) pw, (int) ph, 40, 64, net.minecraft.util.ARGB.white(alpha));
        g.pose().popMatrix();
        *///?} else {
        g.flush();
        quad(new Vector3f[]{new Vector3f(x0, y0 + ph * k, 0), new Vector3f(x0, y0, 0), new Vector3f(x0 + pw * k, y0, 0), new Vector3f(x0 + pw * k, y0 + ph * k, 0)}, alpha);
        //?}
    }

    /** "Chapter One" and the world's name, like the title card of an episode. */
    private static void title(GuiGraphics g, float t, int w, int h) {
        float k = t - TITLE;
        if (k < 0 || k > 3.8f) return;
        float enter = Ease.IN_OUT.apply(Mth.clamp(k / 1.1f, 0, 1));
        float a = enter * Ease.IN_OUT.apply(Mth.clamp((3.8f - k) / 1.0f, 0, 1));
        if (a < 0.02f) return;
        Minecraft mc = Minecraft.getInstance();
        var font = mc.font;
        String name = !cinematicarrival.client.Config.chapterName().isEmpty() ? cinematicarrival.client.Config.chapterName()
                : mc.getSingleplayerServer() != null ? mc.getSingleplayerServer().getWorldData().getLevelName()
                : mc.getCurrentServer() != null ? mc.getCurrentServer().name : "";
        int alpha = Math.max(4, (int) (a * 255)) << 24;
        String ownTitle = cinematicarrival.client.Config.chapterTitle();
        Component chapter = ownTitle.isEmpty() ? Component.translatable("cinematic_beginning.chapter.title") : Component.literal(ownTitle);
        float y = h * 0.24f + (1 - enter) * 5;
        push(g);
        move(g, w * 0.08f, y);
        // Spaced small capitals, a restrained book ornament, then a name that fits any GUI scale.
        // the game's language for the capitals (Turkish i), whole code points for the letters
        String label = net.minecraft.ChatFormatting.stripFormatting(chapter.getString()).toUpperCase(java.util.Locale.forLanguageTag(mc.options.languageCode.replace('_', '-')));
        int[] letters = label.codePoints().toArray();
        int tracking = 2, width = 0;
        for (int c : letters) width += font.width(Character.toString(c)) + tracking;
        float fit = Math.min(1, w * 0.84f / Math.max(1, width)); // a long heading (a server's, the player's) stays on screen
        push(g);
        scale(g, fit);
        int x = 0;
        for (int c : letters) {
            String ch = Character.toString(c);
            g.drawString(font, ch, x, 0, 0xFFFFFF | alpha, true);
            x += font.width(ch) + tracking;
        }
        pop(g);
        int line = Math.round(Math.min(45, w * 0.08f) * enter);
        int ornament = cinematicarrival.client.Config.dividerColor() | ((int) (a * 190) << 24);
        g.fill(0, 17, line, 18, ornament);
        g.fill(line + 12, 17, line * 2 + 12, 18, ornament);
        g.fill(line + 5, 15, line + 7, 20, ornament);
        g.fill(line + 4, 16, line + 8, 19, ornament);
        if (!name.isBlank()) {
            float size = Math.min(1.8f, w * 0.42f / Math.max(1, font.width(name)));
            move(g, 0, 28);
            scale(g, size);
            g.drawString(font, name, 0, 0, 0xFFFFFF | alpha, true);
        }
        pop(g);
    }

    // the GUI's pose: a 3D stack up to 1.21.1, a 2D one after
    private static void push(GuiGraphics g) {
        //? if >=1.21.11 {
        /*g.pose().pushMatrix();
        *///?} else
        g.pose().pushPose();
    }

    private static void pop(GuiGraphics g) {
        //? if >=1.21.11 {
        /*g.pose().popMatrix();
        *///?} else
        g.pose().popPose();
    }

    private static void move(GuiGraphics g, float x, float y) {
        //? if >=1.21.11 {
        /*g.pose().translate(x, y);
        *///?} else
        g.pose().translate(x, y, 0);
    }

    private static void scale(GuiGraphics g, float k) {
        //? if >=1.21.11 {
        /*g.pose().scale(k, k);
        *///?} else
        g.pose().scale(k, k, 1);
    }
}
