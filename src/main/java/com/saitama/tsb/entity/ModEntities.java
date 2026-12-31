package com.saitama.tsb.entity;

import com.saitama.tsb.SaitamaTSB;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final ResourceLocation LAM_TRIEU_ID = SaitamaTSB.id("lam_trieu");
    public static final EntityType<TideEntity> LAM_TRIEU = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            LAM_TRIEU_ID,
            EntityType.Builder.of(TideEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, LAM_TRIEU_ID))
    );

    public static void register() {
        FabricDefaultAttributeRegistry.register(LAM_TRIEU, TideEntity.attributes().build());
    }

    private ModEntities() {}
}
