package com.saitama.tsb.item;

import com.saitama.tsb.SaitamaTSB;
import com.saitama.tsb.entity.ModEntities;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

import java.util.List;
import java.util.stream.Stream;

public final class ModItems {
    public static final Item TRASH_CAN = register("saitama_trash_can",
            new SaitamaTrashCanItem(properties("saitama_trash_can").stacksTo(1)));
    public static final Item SERUM = register("saitama_serum",
            new SaitamaSerumItem(properties("saitama_serum").stacksTo(16)));
    public static final Item KJ_SERUM = register("kj_serum",
            new SaitamaSerumItem(properties("kj_serum").stacksTo(16), SaitamaSerumItem.Power.KJ));
    public static final Item TIDE_SERUM = register("tide_serum",
            new SaitamaSerumItem(properties("tide_serum").stacksTo(16), SaitamaSerumItem.Power.TIDE));

    /** Models for the Five Seasons giant fists (not obtainable by normal gameplay). */
    public static final List<Item> FISTS = Stream.of("spring", "summer", "autumn", "winter", "fifth")
            .map(name -> register("fist_" + name, new Item(properties("fist_" + name))))
            .toList();

    public static final Item TIDE_EGG = register("lam_trieu_spawn_egg",
            new SpawnEggItem(ModEntities.LAM_TRIEU, 0x18948E, 0xFF7662,
                    properties("lam_trieu_spawn_egg")));

    private static Item.Properties properties(String path) {
        ResourceLocation id = SaitamaTSB.id(path);
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
    }

    private static Item register(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, SaitamaTSB.id(path), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> entries.accept(TIDE_EGG));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(TRASH_CAN));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            entries.accept(SERUM);
            entries.accept(KJ_SERUM);
            entries.accept(TIDE_SERUM);
        });
    }

    private ModItems() {}
}
