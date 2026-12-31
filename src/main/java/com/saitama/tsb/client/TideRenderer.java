package com.saitama.tsb.client;

import com.saitama.tsb.SaitamaTSB;
import com.saitama.tsb.entity.TideEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * 1.21.11 entity renderer. Minecraft now renders from immutable-per-frame render states;
 * the old 1.20 entity-based render override was intentionally removed.
 */
public final class TideRenderer extends HumanoidMobRenderer<TideEntity, TideRenderState,
        HumanoidModel<TideRenderState>> {
    private static final ResourceLocation CALM_TEXTURE =
            SaitamaTSB.id("textures/entity/lam_trieu.png");
    private static final ResourceLocation SPRINGTIDE_TEXTURE =
            SaitamaTSB.id("textures/entity/lam_trieu_springtide.png");

    public TideRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public TideRenderState createRenderState() {
        return new TideRenderState();
    }

    @Override
    public void extractRenderState(TideEntity entity, TideRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.springtide = entity.wildLook();
    }

    @Override
    public ResourceLocation getTextureLocation(TideRenderState state) {
        return state.springtide ? SPRINGTIDE_TEXTURE : CALM_TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(TideEntity entity, BlockPos pos) {
        return entity.wildLook() ? 12 : super.getBlockLightLevel(entity, pos);
    }
}
