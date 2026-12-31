package com.saitama.tsb.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.saitama.tsb.entity.TideEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Boss renderer: player-shaped model, Lam Trieu's skins and parts, the mod's body animations. */
public class TideRenderer extends HumanoidMobRenderer<TideEntity, PlayerModel<TideEntity>> {
    public TideRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new TideLayer<TideEntity>(this, ctx.bakeLayer(TideLayer.PARTS), TideEntity::wildLook));
    }

    @Override public ResourceLocation getTextureLocation(TideEntity e) { return e.wildLook() ? TideLayer.SKIN_WILD : TideLayer.SKIN; }

    @Override protected int getBlockLightLevel(TideEntity e, BlockPos pos) {
        return e.wildLook() ? 12 : super.getBlockLightLevel(e, pos);
    }

    @Override public void render(TideEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean pushed = SaitamaAnimations.transformBody(pose, e, partial);
        super.render(e, yaw, partial, pose, buffers, light);
        if (pushed) pose.popPose();
    }
}
