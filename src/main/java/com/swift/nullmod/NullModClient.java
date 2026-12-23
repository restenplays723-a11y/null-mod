package com.swift.nullmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NullModClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(NullMod.MOD_ID + "-client");

    @Override
    public void onInitializeClient() {
        LOGGER.info("Null Mod client initializing");

        // Client-side tick for any visual/render logic related to null entities
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world != null && client.player != null) {
                // Client-side prediction or visual effects for null stasis/binding
            }
        });

        LOGGER.info("Null Mod client initialized");
    }
}
