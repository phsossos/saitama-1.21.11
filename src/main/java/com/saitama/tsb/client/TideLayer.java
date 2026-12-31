package com.saitama.tsb.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.saitama.tsb.SaitamaTSB;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Function;

/** Everything Lam Trieu wears on top of the player model; used by the boss and by players. */
public class TideLayer<T extends LivingEntity> extends RenderLayer<T, PlayerModel<T>> {
    public static final ModelLayerLocation PARTS = new ModelLayerLocation(SaitamaTSB.id("lam_trieu"), "parts");
    public static final ResourceLocation SKIN = SaitamaTSB.id("textures/entity/lam_trieu.png");
    public static final ResourceLocation SKIN_WILD = SaitamaTSB.id("textures/entity/lam_trieu_springtide.png");
    private static final ResourceLocation GLOW = SaitamaTSB.id("textures/entity/lam_trieu_glow.png");
    private static final ResourceLocation HAIR = SaitamaTSB.id("textures/entity/lam_trieu_hair.png");
    private static final ResourceLocation HAIR_WILD = SaitamaTSB.id("textures/entity/lam_trieu_hair_springtide.png");

    private final ModelPart root;
    private final Function<T, Boolean> look;       // null = not Lam Trieu, else whether in Springtide

    public TideLayer(RenderLayerParent<T, PlayerModel<T>> parent, ModelPart root, Function<T, Boolean> look) {
        super(parent);
        this.root = root;
        this.look = look;
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float limb, float limbAmount,
                                 float partial, float age, float headYaw, float headPitch) {
        Boolean wild = look.apply(e);
        if (wild == null || e.isInvisible()) return;
        TideModel.animate(root, age, Math.min(1f, limbAmount));
        int overlay = LivingEntityRenderer.getOverlayCoords(e, 0);
        VertexConsumer hair = buffers.getBuffer(RenderType.entityCutoutNoCull(wild ? HAIR_WILD : HAIR));

        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        root.getChild(wild ? "wild" : "calm").render(pose, hair, light, overlay);
        pose.popPose();

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        root.getChild("tails").render(pose, hair, light, overlay);
        if (wild) {
            root.getChild("fins").render(pose, hair, light, overlay);
            root.getChild("halo").render(pose, hair, 15728880, overlay);
        }
        pose.popPose();

        if (wild)        // glowing tide marks
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), 15728880,
                    OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
    }
}
