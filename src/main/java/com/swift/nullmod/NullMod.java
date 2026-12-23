package com.swift.nullmod;

import com.swift.nullmod.block.ModBlocks;
import com.swift.nullmod.carpet.CarpetSettings;
import com.swift.nullmod.command.NullCommand;
import com.swift.nullmod.entity.ModEntities;
import com.swift.nullmod.item.ModItems;
import com.swift.nullmod.network.ModPackets;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NullMod implements ModInitializer {
    public static final String MOD_ID = "nullmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Null Mod - control the Null");

        ModRegistries.register();

        // Register the /null root command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, dedicated) -> {
            NullCommand.register(dispatcher);
        });

        // Register Carpet settings integration
        CarpetSettings.register();

        // Initialize network
        ModPackets.register();

        // Server tick logic for null entity AI (hive-mind orders, stasis, totem binding)
        ServerTickEvents.END_SERVER_TICK.register(world -> {
            if (world != null && !world.isClient()) {
                NullEntityBase.onServerTick((ServerWorld) world);
            }
        });

        LOGGER.info("Null Mod initialized successfully");
    }
}
