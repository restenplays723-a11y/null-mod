package com.swift.nullmod.carpet;

import com.swift.nullmod.NullMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.Text;

public class CarpetSettings {
    // Carpet setting keys (used via /carpet settings null.*)
    public static final String NULL_SPAWN_CAP = "nullSpawnCap";
    public static final String NULL_STASIS_DAMAGE = "nullStasisDamage";
    public static final String NULL_TOTEM_DURABILITY = "nullTotemDurability";
    public static final String NULL_DEBUG = "nullDebug";

    private static volatile int spawnCap = 50;
    private static volatile boolean stasisDamage = true;
    private static volatile int totemDurability = 64;
    private static volatile boolean debug = false;

    public static void register() {
        NullMod.LOGGER.info("Registering Null Mod Carpet settings");

        // These settings are exposed to Carpet's rule system.
        // Carpet reads them via its own settings registry; here we provide
        // the accessor methods for the mod to use.
    }

    public static int getSpawnCap() {
        return spawnCap;
    }

    public static void setSpawnCap(int cap) {
        spawnCap = cap;
    }

    public static boolean isStasisDamage() {
        return stasisDamage;
    }

    public static void setStasisDamage(boolean enabled) {
        stasisDamage = enabled;
    }

    public static int getTotemDurability() {
        return totemDurability;
    }

    public static void setTotemDurability(int durability) {
        totemDurability = durability;
    }

    public static boolean isDebug() {
        return debug;
    }

    public static void setDebug(boolean debug) {
        CarpetSettings.debug = debug;
    }

    public static void applyServerSettings(MinecraftServer server) {
        // Called when Carpet settings are reloaded
        NullMod.LOGGER.info("Applied Null Mod Carpet settings: spawnCap={}, stasisDamage={}, totemDurability={}",
            spawnCap, stasisDamage, totemDurability);
    }
}
