package com.swift.nullmod.item;

import com.swift.nullmod.NullMod;
import com.swift.nullmod.entity.ModEntities;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModItems {
    public static final Item TOTEM_OF_NULL = registerItem("totem_of_null",
        new Item(new Item.Settings().maxCount(1)));

    public static final Item NULL_SPAWN_EGG = registerItem("null_spawn_egg",
        new SpawnEggItem(ModEntities.NULL_DRONE, 0x1a1a1a, 0x00ffff, new Item.Settings()));

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(NullMod.MOD_ID, name), item);
    }

    public static void register() {
        NullMod.LOGGER.info("Registering Null Mod items");
    }
}
