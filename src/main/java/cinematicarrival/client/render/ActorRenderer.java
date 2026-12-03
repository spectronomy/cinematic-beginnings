package cinematicarrival.client.render;

import cinematicarrival.client.Config;
import cinematicarrival.client.anim.Actor;
import cinematicarrival.client.anim.P;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;

/** Draws the actor with the player's own skin, model type, outer layers and cape, posed from the actor's channels. */
public final class ActorRenderer {
    //? if >=1.21.11 {
    /*private static net.minecraft.client.model.player.PlayerModel wide, slim;
    private static ModelPart capeModel;
    *///?} else
    private static net.minecraft.client.model.PlayerModel<AbstractClientPlayer> wide, slim;
    private static final float RAD = Mth.DEG_TO_RAD, SCALE = 0.9375f;

    /** Per-part opacity multipliers for the materialization effect: legs, body, arms, head. */
    public static float[] partAlpha;

    public static void render(Actor a, float t, PoseStack ps, MultiBufferSource buffers, Vec3 cam, float alphaMul) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null) return;
        float[] v = a.evaluate(t, Config.BLINKING.get());
        float alpha = Mth.clamp(v[P.ALPHA.ordinal()] * alphaMul, 0, 1);
        if (alpha <= 0.01f) return;

        //? if >=1.21.11 {
        /*net.minecraft.world.entity.player.PlayerSkin skin = player.getSkin();
        ResourceLocation skinTex = skin.body().texturePath(), cape = skin.cape() == null ? null : skin.cape().texturePath();
        boolean slim = skin.model() == net.minecraft.world.entity.player.PlayerModelType.SLIM;
        var model = model(slim);
        *///?} elif >=1.21 {
        net.minecraft.client.resources.PlayerSkin skin = player.getSkin();
        ResourceLocation skinTex = skin.texture(), cape = skin.capeTexture();
        boolean slim = skin.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        //?} else {
        /*ResourceLocation skinTex = player.getSkinTextureLocation(), cape = player.getCloakTextureLocation();
        boolean slim = "slim".equals(player.getModelName());
        *///?}
        //? if <1.21.11
        net.minecraft.client.model.PlayerModel<AbstractClientPlayer> model = model(slim);
        pose(model, v, player);

        Vec3 hip = a.hipsOf(t, v); // with the procedural bob, and over the planted feet when they are planted
        double x = hip.x, y = hip.y, z = hip.z;
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(x, y + 0.6, z));

        ps.pushPose();
        ps.translate(x - cam.x, y - cam.y, z - cam.z);
        ps.mulPose(Axis.YP.rotationDegrees(180 - v[P.YAW.ordinal()]));
        ps.mulPose(Axis.XP.rotationDegrees(-(v[P.LEAN.ordinal()] + v[P.BEND.ordinal()])));
        ps.mulPose(Axis.ZP.rotationDegrees(-v[P.ROLL.ordinal()]));
        // a player Figura dresses is drawn by the player's own renderer, the one Figura dresses; that renderer has no
        // fade, so the body is simply there from half opacity on (and seen through the eyes, only the bare arms show)
        boolean dressed = partAlpha == null && !Puppet.failed && (Puppet.MODEL_MODS || Figura.dresses(player.getUUID()));
        if (dressed && alpha >= 0.5f) Puppet.draw(player, v, hip, a.speed(t), ps, buffers, light);
        ps.scale(SCALE, SCALE, SCALE);
        ps.scale(-1, -1, 1);
        ps.translate(0, -0.75, 0);

        if (!dressed) {
            int color = (int) (alpha * 255) << 24 | 0xFFFFFF;
            float lid = v[P.EYES.ordinal()];
            // a skin with its own closed eyes (made for Entity Texture Features) blinks with those, half closed first if drawn
            SkinEyes.Blink own = lid > 0.25f ? SkinEyes.blink(skinTex) : null;
            ResourceLocation tex = own == null ? skinTex : lid > 0.7f || own.half() == null ? own.closed() : own.half();
            // fully there, it is drawn like any player (cutout): shader packs put it in their opaque pass with its
            // depth, so a glow drawn later (the rift's rim) stays behind it; translucent only while it fades
            RenderType type = alpha >= 0.999f && partAlpha == null ? RenderType.entityCutoutNoCull(tex) : RenderType.entityTranslucent(tex);
            if (partAlpha == null) {
                Verts.model(model, ps, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY, color);
            } else { // materializing: each group of parts fades in on its own
                VertexConsumer vc = buffers.getBuffer(type);
                //? if >=1.21.11 {
                /*// the outer layers are children of their limbs now, drawn with them
                ModelPart[][] groups = {{model.leftLeg, model.rightLeg}, {model.body}, {model.leftArm, model.rightArm}, {model.head}};
                *///?} else {
                ModelPart[][] groups = {{model.leftLeg, model.rightLeg, model.leftPants, model.rightPants}, {model.body, model.jacket},
                        {model.leftArm, model.rightArm, model.leftSleeve, model.rightSleeve}, {model.head, model.hat}};
                //?}
                for (int i = 0; i < groups.length; i++) {
                    float pa = Mth.clamp(partAlpha[i], 0, 1) * alpha;
                    if (pa <= 0.01f) continue;
                    int c = (int) (pa * 255) << 24 | 0xFFFFFF;
                    for (ModelPart p : groups[i]) if (p.visible) Verts.part(p, ps, vc, light, OverlayTexture.NO_OVERLAY, c);
                }
            }

            SkinEyes.Eyes eyes = lid > 0.02f ? SkinEyes.of(skinTex) : null; // null for a skin with its own closed eyes
            if (eyes != null && (partAlpha == null || partAlpha[3] > 0.99f)) eyelids(model, ps, buffers.getBuffer(type), light, lid, alpha, eyes);

            if (alpha > 0.95f && cape != null && player.isModelPartShown(PlayerModelPart.CAPE) && partAlpha == null) {
                ps.pushPose();
                ps.translate(0, 0, 0.125);
                float sway = Mth.clamp(a.speed(t) * 16, 0, 40) + Mth.sin(t * 1.3f) * 1.5f + 6;
                ps.mulPose(Axis.XP.rotationDegrees(sway + v[P.BEND.ordinal()] * 0.5f));
                ps.mulPose(Axis.YP.rotationDegrees(180));
                //? if >=1.21.11 {
                /*// the cape has a model of its own now: its one part, as the old player model's cloak was
                if (capeModel == null) capeModel = mc.getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_CAPE).getChild("body").getChild("cape");
                capeModel.resetPose();
                capeModel.setPos(0, 0, 0);
                capeModel.setRotation(0, 0, 0);
                capeModel.render(ps, buffers.getBuffer(RenderType.entitySolid(cape)), light, OverlayTexture.NO_OVERLAY);
                *///?} else
                model.renderCloak(ps, buffers.getBuffer(RenderType.entitySolid(cape)), light, OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }
        }

        // remember where the hands are, for props held in them (a map, a book)
        for (HumanoidArm arm : HumanoidArm.values()) {
            ps.pushPose();
            //? if >=1.21.11 {
            /*model.translateToHand(null, arm, ps);
            *///?} else
            model.translateToHand(arm, ps);
            org.joml.Vector3f p = ps.last().pose().transformPosition(new org.joml.Vector3f(arm == HumanoidArm.LEFT ? 1 / 16f : -1 / 16f, 9.5f / 16f, 0));
            Vec3 w = cam.add(p.x, p.y, p.z);
            if (arm == HumanoidArm.LEFT) a.handL = w; else a.handR = w;
            ps.popPose();
        }
        a.handT = t;

        for (Actor.Hold h : a.holds) {
            if (t < h.t0() || t > h.t1()) continue;
            ps.pushPose();
            //? if >=1.21.11 {
            /*model.translateToHand(null, h.arm(), ps);
            *///?} else
            model.translateToHand(h.arm(), ps);
            ps.mulPose(Axis.XP.rotationDegrees(-90));
            ps.mulPose(Axis.YP.rotationDegrees(180));
            ps.translate((h.arm() == HumanoidArm.LEFT ? -1 : 1) / 16f, 0.125, -0.625);
            h.what().render(ps, buffers, light, t);
            ps.popPose();
        }
        ps.popPose();
    }

    //? if >=1.21.11 {
    /*private static net.minecraft.client.model.player.PlayerModel model(boolean isSlim) {
        var models = Minecraft.getInstance().getEntityModels();
        if (isSlim) return slim != null ? slim : (slim = new net.minecraft.client.model.player.PlayerModel(models.bakeLayer(ModelLayers.PLAYER_SLIM), true));
        return wide != null ? wide : (wide = new net.minecraft.client.model.player.PlayerModel(models.bakeLayer(ModelLayers.PLAYER), false));
    }

    /^* Models are baked from the current resource packs; rebuild after a reload. ^/
    public static void reset() { wide = slim = null; capeModel = null; SkinEyes.reset(); }

    private static void pose(net.minecraft.client.model.player.PlayerModel m, float[] v, AbstractClientPlayer player) {
    *///?} else {
    private static net.minecraft.client.model.PlayerModel<AbstractClientPlayer> model(boolean isSlim) {
        var models = Minecraft.getInstance().getEntityModels();
        if (isSlim) return slim != null ? slim : (slim = new net.minecraft.client.model.PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM), true));
        return wide != null ? wide : (wide = new net.minecraft.client.model.PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER), false));
    }

    /** Models are baked from the current resource packs; rebuild after a reload. */
    public static void reset() { wide = slim = null; SkinEyes.reset(); }

    /** Called by the player model once it has set itself up for the actor's stand-in (PlayerModelMixin). */
    public static void poseStandIn(net.minecraft.client.model.PlayerModel<?> m) { pose(m, Puppet.pose, Minecraft.getInstance().player); }

    private static void pose(net.minecraft.client.model.PlayerModel<?> m, float[] v, AbstractClientPlayer player) {
        m.young = false;
        m.riding = false;
        m.crouching = false;
        m.attackTime = 0;
    //?}
        //? if >=26.1 {
        /*for (ModelPart p : new ModelPart[]{m.head, m.body, m.leftArm, m.rightArm, m.leftLeg, m.rightLeg}) p.visible = true;
        *///?} else
        m.setAllVisible(true);
        m.hat.visible = player.isModelPartShown(PlayerModelPart.HAT);
        m.jacket.visible = player.isModelPartShown(PlayerModelPart.JACKET);
        m.leftPants.visible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
        m.rightPants.visible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
        m.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        m.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);

        float twist = v[P.TWIST.ordinal()] * RAD, bend = v[P.BEND.ordinal()], shrug = v[P.SHRUG.ordinal()];
        m.body.setPos(0, 0, 0);
        m.body.setRotation(0, twist, 0);
        m.head.setPos(0, 0, 0);
        m.head.setRotation(v[P.HEAD_P.ordinal()] * RAD, v[P.HEAD_Y.ordinal()] * RAD + twist, v[P.HEAD_R.ordinal()] * RAD);
        m.rightArm.setPos(-Mth.cos(twist) * 5, 2 - shrug, Mth.sin(twist) * 5);
        m.leftArm.setPos(Mth.cos(twist) * 5, 2 - shrug, -Mth.sin(twist) * 5);
        m.rightArm.setRotation(v[P.RA_X.ordinal()] * RAD, v[P.RA_Y.ordinal()] * RAD + twist, v[P.RA_Z.ordinal()] * RAD);
        m.leftArm.setRotation(v[P.LA_X.ordinal()] * RAD, -v[P.LA_Y.ordinal()] * RAD + twist, -v[P.LA_Z.ordinal()] * RAD);
        // the waist bend tips the torso around the hips, so the legs turn back by the same angle and stay put
        m.rightLeg.setPos(-1.9f, 12 - v[P.RF_LIFT.ordinal()] * 16 / SCALE, 0);
        m.leftLeg.setPos(1.9f, 12 - v[P.LF_LIFT.ordinal()] * 16 / SCALE, 0);
        m.rightLeg.setRotation((v[P.RL_X.ordinal()] - bend) * RAD, v[P.RL_Y.ordinal()] * RAD, v[P.RL_Z.ordinal()] * RAD);
        m.leftLeg.setRotation((v[P.LL_X.ordinal()] - bend) * RAD, -v[P.LL_Y.ordinal()] * RAD, -v[P.LL_Z.ordinal()] * RAD);
        //? if <1.21.11 {
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
        //?}
    }

    /**
     * Blinks without painting over the skin: a lid over the eye rows that SkinEyes found, each column a copy of that
     * column's own skin texel from above the eye (never the eyebrow), so it is always the player's own skin colour.
     */
    private static void eyelids(
            //? if >=1.21.11 {
            /*net.minecraft.client.model.player.PlayerModel m,
            *///?} else
            net.minecraft.client.model.PlayerModel<?> m,
            PoseStack ps, VertexConsumer vc, int light, float closed, float alpha, SkinEyes.Eyes e) {
        ps.pushPose();
        m.head.translateAndRotate(ps);
        // the hat layer is the face grown by half a pixel all round: 9 pixels where the face has 8
        float px = e.onHat() ? 9 / 8f : 1, left = e.onHat() ? -4.5f : -4, high = e.onHat() ? -8.5f : -8, z = (e.onHat() ? -4.53f : -4.02f) / 16;
        int a = (int) (alpha * 255);
        org.joml.Matrix4f pose = ps.last().pose();
        org.joml.Vector3f n = ps.last().normal().transform(new org.joml.Vector3f(0, 0, -1)).normalize();
        for (int c = 0; c < 8; c++) {
            if (e.colTop()[c] < 0) continue; // no eye in this column
            float top = (high + e.colTop()[c] * px) / 16, bottom = top + closed * (e.colBottom()[c] - e.colTop()[c] + 1) * px / 16;
            float x0 = (left + c * px) / 16, x1 = x0 + px / 16;
            float u = (e.srcU()[c] + 0.5f) / 64, v = (e.srcV()[c] + 0.5f) / 64; // the centre of one texel, stretched over the lid
            Verts.entity(vc, pose, x0, top, z, 255, 255, 255, a, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
            Verts.entity(vc, pose, x0, bottom, z, 255, 255, 255, a, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
            Verts.entity(vc, pose, x1, bottom, z, 255, 255, 255, a, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
            Verts.entity(vc, pose, x1, top, z, 255, 255, 255, a, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
        }
        ps.popPose();
    }

    private ActorRenderer() {}
}
