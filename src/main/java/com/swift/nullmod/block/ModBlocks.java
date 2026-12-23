package com.swift.nullmod.block;

import com.swift.nullmod.NullMod;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityType;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModBlocks {
    public static final Block NULL_FORGE = registerBlock("null_forge",
        new NullForgeBlock(Block.Settings.create().mapColor(MapColor.NETHER_WARTS_BLOCK).strength(5.0f, 1200.0f)));

    public static final BlockEntityType<NullForgeBlockEntity> NULL_FORGE_BLOCK_ENTITY = registerBlockEntity(
        "null_forge_block_entity",
        BlockEntityType.Builder.create(NullForgeBlockEntity::new, NULL_FORGE));

    private static Block registerBlock(String name, Block block) {
        Block registered = Registry.register(Registries.BLOCK, new Identifier(NullMod.MOD_ID, name), block);
        Registry.register(Registries.ITEM, new Identifier(NullMod.MOD_ID, name),
            new BlockItem(registered, new net.minecraft.item.Item.Settings()));
        return registered;
    }

    private static BlockEntityType<NullForgeBlockEntity> registerBlockEntity(String name,
        BlockEntityType.Builder<NullForgeBlockEntity> builder) {
        return Registry.register(Registries.BLOCK_ENTITY_TYPE, new Identifier(NullMod.MOD_ID, name), builder.build());
    }

    public static void register() {
        NullMod.LOGGER.info("Registering Null Mod blocks");
    }
}
