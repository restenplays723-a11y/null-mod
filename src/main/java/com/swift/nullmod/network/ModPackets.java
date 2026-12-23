package com.swift.nullmod.network;

import com.swift.nullmod.NullMod;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayPayloadHandler;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public class ModPackets {
    // Custom payload types for client-server sync (e.g., null stasis visual effects)
    // Currently unused but reserved for future client-side null rendering

    public static void register() {
        NullMod.LOGGER.info("Null Mod network registered");
    }

    // Placeholder for future payload registration
    // Example pattern:
    // public static final CustomPayload.Id<SyncStasisPayload> SYNC_STASIS_ID =
    //     new CustomPayload.Id<>(new Identifier(NullMod.MOD_ID, "sync_stasis"));
}
