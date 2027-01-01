package com.saitama.tsb.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.saitama.tsb.entity.KjBossEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The KJ boss: the default Minecraft skin, moved by the mod's KJ body animations. */
public class KjBossRenderer extends HumanoidMobRenderer<KjBossEntity, PlayerModel<KjBossEntity>> {
    private static final ResourceLocation SKIN = new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");

    public KjBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override public ResourceLocation getTextureLocation(KjBossEntity e) { return SKIN; }

    @Override public void render(KjBossEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean pushed = SaitamaAnimations.transformBody(pose, e, partial);
        super.render(e, yaw, partial, pose, buffers, light);
        if (pushed) pose.popPose();
    }
}
