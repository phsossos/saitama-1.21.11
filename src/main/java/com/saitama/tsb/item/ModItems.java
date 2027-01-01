package com.saitama.tsb.item;

import com.saitama.tsb.SaitamaTSB;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SaitamaTSB.MOD_ID);

    public static final RegistryObject<Item> TRASH_CAN = ITEMS.register("saitama_trash_can",
            () -> new SaitamaTrashCanItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SERUM = ITEMS.register("saitama_serum",
            () -> new SaitamaSerumItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> KJ_SERUM = ITEMS.register("kj_serum",
            () -> new SaitamaSerumItem(new Item.Properties().stacksTo(16), SaitamaSerumItem.Power.KJ));

    public static final RegistryObject<Item> TIDE_SERUM = ITEMS.register("tide_serum",
            () -> new SaitamaSerumItem(new Item.Properties().stacksTo(16), SaitamaSerumItem.Power.TIDE));

    /** Models for the Five Seasons giant fists (not obtainable). Order matches GiantFistManager.Season. */
    public static final java.util.List<RegistryObject<Item>> FISTS =
            java.util.stream.Stream.of("spring", "summer", "autumn", "winter", "fifth")
                    .map(n -> ITEMS.register("fist_" + n, () -> new Item(new Item.Properties()))).toList();

    public static final RegistryObject<Item> TIDE_EGG = ITEMS.register("lam_trieu_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.saitama.tsb.entity.ModEntities.LAM_TRIEU,
                    0x18948E, 0xFF7662, new Item.Properties()));

    public static final RegistryObject<Item> KJ_BOSS_EGG = ITEMS.register("kj_boss_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(com.saitama.tsb.entity.ModEntities.KJ_BOSS,
                    0x232323, 0xC8102E, new Item.Properties()));

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) { e.accept(TIDE_EGG); e.accept(KJ_BOSS_EGG); }
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(TRASH_CAN);
            if (e.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) { e.accept(SERUM); e.accept(KJ_SERUM); e.accept(TIDE_SERUM); }
        });
    }
}
