package com.swift.nullmod.registry;

import com.swift.nullmod.NullMod;
import com.swift.nullmod.block.ModBlocks;
import com.swift.nullmod.entity.ModEntities;
import com.swift.nullmod.item.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModRegistries {
    public static void register() {
        ModEntities.register();
        ModItems.register();
        ModBlocks.register();

        // Add items to the creative tab (building blocks / misc category)
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> {
            entries.add(ModItems.NULL_SPAWN_EGG);
        });

        NullMod.LOGGER.info("Null Mod registries loaded");
    }
}
