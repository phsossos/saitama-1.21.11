package com.saitama.tsb.entity;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SaitamaTSB.MOD_ID);

    public static final RegistryObject<EntityType<TideEntity>> LAM_TRIEU = ENTITIES.register("lam_trieu",
            () -> EntityType.Builder.of(TideEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).fireImmune().build("lam_trieu"));

    public static final RegistryObject<EntityType<KjBossEntity>> KJ_BOSS = ENTITIES.register("kj_boss",
            () -> EntityType.Builder.<KjBossEntity>of(KjBossEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).fireImmune().build("kj_boss"));

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(LAM_TRIEU.get(), TideEntity.attributes().build());
            e.put(KJ_BOSS.get(), TideEntity.attributes().build());
        });
    }
}
