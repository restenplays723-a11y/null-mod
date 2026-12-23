package com.swift.nullmod.entity;

import com.swift.nullmod.NullMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static final EntityType<NullDroneEntity> NULL_DRONE = register("null_drone",
        EntityType.Builder.create(NullDroneEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.9f));

    public static final EntityType<NullEnforcerEntity> NULL_ENFORCER = register("null_enforcer",
        EntityType.Builder.create(NullEnforcerEntity::new, SpawnGroup.MONSTER).dimensions(0.7f, 2.1f));

    public static final EntityType<NullCommanderEntity> NULL_COMMANDER = register("null_commander",
        EntityType.Builder.create(NullCommanderEntity::new, SpawnGroup.MONSTER).dimensions(0.7f, 2.1f));

    public static final EntityType<NullTotemBearerEntity> NULL_TOTEM_BEARER = register("null_totem_bearer",
        EntityType.Builder.create(NullTotemBearerEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.9f));

    private static <T extends net.minecraft.entity.Entity> EntityType<T> register(String id,
        EntityType.Builder<T> builder) {
        return Registry.register(Registries.ENTITY_TYPE, new Identifier(NullMod.MOD_ID, id), builder.build());
    }

    public static void register() {
        NullMod.LOGGER.info("Registering Null Mod entities");
    }
}
