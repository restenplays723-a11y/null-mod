package com.swift.nullmod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.swift.nullmod.NullMod;
import com.swift.nullmod.entity.NullDroneEntity;
import com.swift.nullmod.entity.NullEntityBase;
import com.swift.nullmod.entity.NullEnforcerEntity;
import com.swift.nullmod.entity.NullTotemBearerEntity;
import com.swift.nullmod.entity.ModEntities;
import com.swift.nullmod.item.ModItems;
import com.swift.nullmod.item.TotemOfNullItem;
import com.swift.nullmod.block.ModBlocks;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.pos.Vec3PosArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class NullCommand {

    private static final SimpleCommandExceptionType NO_NULLS_CONTROLLED =
        new SimpleCommandExceptionType(Text.literal("You are not controlling any null entities."));
    private static final SimpleCommandExceptionType INVALID_TYPE =
        new SimpleCommandExceptionType(Text.literal("Invalid null type. Use: drone, enforcer, commander, totem_bearer"));

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("null")
            .requires(source -> source.hasPermissionLevel(2))
            .then(CommandManager.literal("summon")
                .then(CommandManager.argument("type", StringArgumentType.string())
                    .suggests((context, builder) -> {
                        builder.suggest("drone").suggest("enforcer").suggest("commander").suggest("totem_bearer");
                        return builder.buildFuture();
                    })
                    .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 100))
                        .then(CommandManager.argument("pos", Vec3PosArgumentType.vec3Pos())
                            .executes(NullCommand::summonAtPos)
                        )
                        .executes(NullCommand::summonAtSource)
                    )
                    .then(CommandManager.argument("pos", Vec3PosArgumentType.vec3Pos())
                        .executes(NullCommand::summonOneAtPos)
                    )
                    .executes(NullCommand::summonOneAtSource)
                )
            )
            .then(CommandManager.literal("bind")
                .executes(NullCommand::bindTotem)
            )
            .then(CommandManager.literal("order")
                .then(CommandManager.argument("target", StringArgumentType.string())
                    .suggests((context, builder) -> {
                        builder.suggest("all");
                        ServerPlayerEntity player = context.getSource().getPlayer();
                        if (player != null) {
                            for (UUID uuid : NullEntityBase.getControlledBy(player.getUuid())) {
                                builder.suggest(uuid.toString());
                            }
                        }
                        return builder.buildFuture();
                    })
                    .then(CommandManager.argument("order", StringArgumentType.string())
                        .suggests((context, builder) -> {
                            builder.suggest("follow").suggest("stay").suggest("attack")
                                .suggest("wander").suggest("stasis").suggest("return");
                            return builder.buildFuture();
                        })
                        .executes(NullCommand::order)
                    )
                    .executes(context -> {
                        throw new SimpleCommandExceptionType(Text.literal("Specify an order: follow, stay, attack, wander, stasis, return")).create();
                    })
                )
            )
            .then(CommandManager.literal("totem")
                .then(CommandManager.literal("give")
                    .executes(NullCommand::totemGive)
                )
                .then(CommandManager.literal("take")
                    .executes(NullCommand::totemTake)
                )
                .then(CommandManager.literal("info")
                    .executes(NullCommand::totemInfo)
                )
            )
            .then(CommandManager.literal("stasis")
                .then(CommandManager.argument("target", StringArgumentType.string())
                    .then(CommandManager.argument("duration", IntegerArgumentType.integer(0, 36000))
                        .executes(NullCommand::stasisWithDuration)
                    )
                    .executes(NullCommand::stasisDefault)
                )
            )
            .then(CommandManager.literal("release")
                .then(CommandManager.argument("target", StringArgumentType.string())
                    .suggests((context, builder) -> {
                        builder.suggest("all");
                        ServerPlayerEntity player = context.getSource().getPlayer();
                        if (player != null) {
                            for (UUID uuid : NullEntityBase.getControlledBy(player.getUuid())) {
                                builder.suggest(uuid.toString());
                            }
                        }
                        return builder.buildFuture();
                    })
                    .executes(NullCommand::release)
                )
                .executes(NullCommand::releaseAll)
            )
            .then(CommandManager.literal("list")
                .executes(NullCommand::listControlled)
            )
            .then(CommandManager.literal("forge")
                .then(CommandManager.literal("create")
                    .executes(NullCommand::forgeCreate)
                )
                .then(CommandManager.literal("consume")
                    .executes(NullCommand::forgeConsume)
                )
                .then(CommandManager.literal("recipe")
                    .executes(NullCommand::forgeRecipe)
                )
            )
            .then(CommandManager.literal("purge")
                .executes(NullCommand::purge)
            )
            .then(CommandManager.literal("settings")
                .executes(NullCommand::settings)
            )
            .executes(context -> {
                context.getSource().sendFeedback(() -> Text.literal("Null Mod commands: /null summon|bind|order|totem|stasis|release|list|forge|purge|settings"), false);
                return 0;
            })
        );
    }

    /* ---------------------------------------------------------------- *
     *  /null summon <type> [amount] [pos]                              *
     * ---------------------------------------------------------------- */

    private static int summonAtSource(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String type = StringArgumentType.getString(context, "type");
        int amount = context.getArgument("amount", Integer.class);
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        Vec3d pos = source.getPosition();
        return spawnNulls(world, type, amount, pos, source);
    }

    private static int summonOneAtSource(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String type = StringArgumentType.getString(context, "type");
        ServerCommandSource source = context.getSource();
        return spawnNulls(source.getWorld(), type, 1, source.getPosition(), source);
    }

    private static int summonOneAtPos(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String type = StringArgumentType.getString(context, "type");
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        Vec3d pos = Vec3PosArgumentType.getVec3Pos(context, "pos").getPos(world);
        return spawnNulls(world, type, 1, pos, source);
    }

    private static int summonAtPos(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String type = StringArgumentType.getString(context, "type");
        int amount = context.getArgument("amount", Integer.class);
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        Vec3d pos = Vec3PosArgumentType.getVec3Pos(context, "pos").getPos(world);
        return spawnNulls(world, type, amount, pos, source);
    }

    private static int spawnNulls(ServerWorld world, String type, int amount, Vec3d pos, ServerCommandSource source) {
        EntityType<? extends Entity> entityType;
        switch (type.toLowerCase()) {
            case "drone" -> entityType = ModEntities.NULL_DRONE;
            case "enforcer" -> entityType = ModEntities.NULL_ENFORCER;
            case "commander" -> entityType = ModEntities.NULL_COMMANDER;
            case "totem_bearer" -> entityType = ModEntities.NULL_TOTEM_BEARER;
            default -> throw INVALID_TYPE.create();
        }

        int spawned = 0;
        for (int i = 0; i < amount; i++) {
            Entity entity = entityType.spawn(world, pos, SpawnReason.COMMAND);
            if (entity instanceof NullEntityBase nullEntity) {
                // Spawned nulls are unbound by default
                spawned++;
            }
        }

        source.sendFeedback(() -> Text.literal("Spawned " + spawned + " " + type + "(s) at " +
            (int) pos.getX() + ", " + (int) pos.getY() + ", " + (int) pos.getZ()), false);
        return spawned;
    }

    /* ---------------------------------------------------------------- *
     *  /null bind                                                      *
     * ---------------------------------------------------------------- */

    private static int bindTotem(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        ItemStack mainHand = player.getMainHandStack();
        if (mainHand.getItem() == ModItems.TOTEM_OF_NULL) {
            TotemOfNullItem.setBoundTo(mainHand, player.getUuid());
            player.sendMessage(Text.literal("Totem of Null bound to you.").formatted(Formatting.GREEN), true);
            return 1;
        }

        source.sendError(Text.literal("Hold a Totem of Null in your main hand to bind it."));
        return 0;
    }

    /* ---------------------------------------------------------------- *
     *  /null order <target> <order>                                    *
     * ---------------------------------------------------------------- */

    private static int order(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String target = StringArgumentType.getString(context, "target");
        String order = StringArgumentType.getString(context, "order");
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        List<UUID> targets;
        if ("all".equalsIgnoreCase(target)) {
            targets = NullEntityBase.getControlledBy(player.getUuid());
        } else {
            try {
                UUID uuid = UUID.fromString(target);
                targets = List.of(uuid);
            } catch (IllegalArgumentException e) {
                source.sendError(Text.literal("Invalid target. Use 'all' or a UUID."));
                return 0;
            }
        }

        int affected = 0;
        for (UUID uuid : targets) {
            Entity entity = source.getWorld().getEntityByUuid(uuid);
            if (entity instanceof NullEntityBase nullEntity) {
                LivingEntity attackTarget = null;
                if ("attack".equalsIgnoreCase(order)) {
                    // Attack nearest player that isn't the controller
                    Collection<PlayerEntity> players = source.getWorld().getPlayers();
                    attackTarget = players.stream()
                        .filter(p -> !p.getUuid().equals(player.getUuid()))
                        .findFirst().orElse(null);
                }
                nullEntity.executeOrder(order, attackTarget);
                affected++;
            }
        }

        source.sendFeedback(() -> Text.literal("Ordered " + affected + " null(s): " + order), false);
        return affected;
    }

    /* ---------------------------------------------------------------- *
     *  /null totem <give|take|info>                                    *
     * ---------------------------------------------------------------- */

    private static int totemGive(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        ItemStack totem = new ItemStack(ModItems.TOTEM_OF_NULL);
        if (player.getInventory().insertStack(totem)) {
            source.sendFeedback(() -> Text.literal("Given Totem of Null."), false);
            return 1;
        } else {
            player.dropItem(totem, false);
            source.sendFeedback(() -> Text.literal("Inventory full - Totem of Null dropped at your feet."), false);
            return 1;
        }
    }

    private static int totemTake(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        boolean removed = false;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.getItem() == ModItems.TOTEM_OF_NULL) {
                stack.setCount(0);
                removed = true;
            }
        }

        if (removed) {
            source.sendFeedback(() -> Text.literal("Removed all Totems of Null from your inventory."), false);
            return 1;
        } else {
            source.sendError(Text.literal("You have no Totems of Null."));
            return 0;
        }
    }

    private static int totemInfo(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        int count = 0;
        UUID bound = null;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.getItem() == ModItems.TOTEM_OF_NULL) {
                count++;
                if (bound == null) {
                    bound = TotemOfNullItem.getBoundTo(stack);
                }
            }
        }

        source.sendFeedback(() -> {
            Text text = Text.literal("Totems: " + count);
            if (bound != null) {
                text = Text.literal("Totems: " + count + ", Bound to: " + bound);
            }
            return text;
        }, false);
        return count;
    }

    /* ---------------------------------------------------------------- *
     *  /null stasis <target> [duration]                                *
     * ---------------------------------------------------------------- */

    private static int stasisDefault(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String target = StringArgumentType.getString(context, "target");
        return applyStasis(context, target, 600); // 30 seconds
    }

    private static int stasisWithDuration(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String target = StringArgumentType.getString(context, "target");
        int duration = IntegerArgumentType.getInteger(context, "duration");
        return applyStasis(context, target, duration);
    }

    private static int applyStasis(CommandContext<ServerCommandSource> context, String target, int duration) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();

        Entity entity = findEntity(world, target);
        if (entity == null) {
            source.sendError(Text.literal("Entity not found: " + target));
            return 0;
        }

        if (!(entity instanceof LivingEntity living)) {
            source.sendError(Text.literal("Target is not a living entity."));
            return 0;
        }

        if (entity instanceof NullEntityBase nullEntity) {
            nullEntity.setStasis(true, duration);
        } else {
            // For non-null entities, we apply a tag-based stasis via NBT or just freeze
            living.setVelocity(0, 0, 0);
        }

        source.sendFeedback(() -> Text.literal("Stasis applied to " + target + " for " + duration + " ticks."), false);
        return 1;
    }

    /* ---------------------------------------------------------------- *
     *  /null release <target|all>                                      *
     * ---------------------------------------------------------------- */

    private static int release(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String target = StringArgumentType.getString(context, "target");
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        if ("all".equalsIgnoreCase(target)) {
            NullEntityBase.releaseAll(player.getUuid());
            source.sendFeedback(() -> Text.literal("Released all controlled nulls."), false);
            return 1;
        }

        try {
            UUID uuid = UUID.fromString(target);
            Entity entity = world.getEntityByUuid(uuid);
            if (entity instanceof NullEntityBase nullEntity) {
                nullEntity.setBoundTo(null);
                source.sendFeedback(() -> Text.literal("Released null entity " + uuid), false);
                return 1;
            } else {
                source.sendError(Text.literal("Entity is not a null."));
                return 0;
            }
        } catch (IllegalArgumentException e) {
            source.sendError(Text.literal("Invalid target. Use 'all' or a UUID."));
            return 0;
        }
    }

    private static int releaseAll(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        NullEntityBase.releaseAll(player.getUuid());
        source.sendFeedback(() -> Text.literal("Released all controlled nulls."), false);
        return 1;
    }

    /* ---------------------------------------------------------------- *
     *  /null list                                                      *
     * ---------------------------------------------------------------- */

    private static int listControlled(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        List<UUID> controlled = NullEntityBase.getControlledBy(player.getUuid());
        if (controlled.isEmpty()) {
            source.sendFeedback(() -> Text.literal("No null entities under your control."), false);
            return 0;
        }

        StringBuilder sb = new StringBuilder("Controlled nulls (" + controlled.size() + "):\n");
        for (UUID uuid : controlled) {
            Entity entity = source.getWorld().getEntityByUuid(uuid);
            if (entity != null) {
                sb.append(" - ").append(entity.getType().getTranslationKey())
                    .append(" [").append(uuid.toString().substring(0, 8)).append("]");
                if (entity instanceof NullEntityBase nullEntity) {
                    sb.append(nullEntity.isInStasis() ? " [STASIS]" : "")
                        .append(nullEntity.isHostile() ? " [HOSTILE]" : "");
                }
                sb.append("\n");
            }
        }

        source.sendFeedback(() -> Text.literal(sb.toString()), false);
        return controlled.size();
    }

    /* ---------------------------------------------------------------- *
     *  /null forge <create|consume|recipe>                             *
     * ---------------------------------------------------------------- */

    private static int forgeCreate(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        BlockPos pos = player.getBlockPos().add(0, 1, 0);
        if (world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, ModBlocks.NULL_FORGE.getDefaultState());
            source.sendFeedback(() -> Text.literal("Null Forge created at your feet."), false);
            return 1;
        } else {
            source.sendError(Text.literal("No space to create Null Forge."));
            return 0;
        }
    }

    private static int forgeConsume(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        BlockPos pos = player.getBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos check = pos.add(dx, dy, dz);
                    if (world.getBlockState(check).getBlock() == ModBlocks.NULL_FORGE) {
                        world.setBlockState(check, net.minecraft.block.Blocks.AIR.getDefaultState());
                        source.sendFeedback(() -> Text.literal("Consumed Null Forge at " + check.getX() + ", " + check.getY() + ", " + check.getZ()), false);
                        return 1;
                    }
                }
            }
        }

        source.sendError(Text.literal("No Null Forge nearby to consume."));
        return 0;
    }

    private static int forgeRecipe(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.literal("Null Forge recipes: Place Totem of Null + Nether Star + Obsidian to craft an Impossibility Item."), false);
        return 0;
    }

    /* ---------------------------------------------------------------- *
     *  /null purge                                                     *
     * ---------------------------------------------------------------- */

    private static int purge(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        ServerPlayerEntity player = source.getPlayer();

        if (player == null) {
            source.sendError(Text.literal("Must be run by a player."));
            return 0;
        }

        // Release all controlled nulls
        NullEntityBase.releaseAll(player.getUuid());

        // Kill/despawn all null entities in the world
        int purged = 0;
        List<Entity> entities = world.getEntities();
        for (Entity entity : entities) {
            if (entity instanceof NullEntityBase) {
                entity.discard();
                purged++;
            }
        }

        source.sendFeedback(() -> Text.literal("Purged " + purged + " null entities from the world."), false);
        return purged;
    }

    /* ---------------------------------------------------------------- *
     *  /null settings                                                  *
     * ---------------------------------------------------------------- */

    private static int settings(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.literal("Null Mod settings: Use /carpet settings null.* to configure."), false);
        return 0;
    }

    /* ---------------------------------------------------------------- *
     *  Helpers                                                         *
     * ---------------------------------------------------------------- */

    private static Entity findEntity(ServerWorld world, String target) {
        // Try UUID first
        try {
            UUID uuid = UUID.fromString(target);
            Entity entity = world.getEntityByUuid(uuid);
            if (entity != null) {
                return entity;
            }
        } catch (IllegalArgumentException ignored) {
        }

        // Try player name
        ServerPlayerEntity player = world.getPlayerByName(target);
        if (player != null) {
            return player;
        }

        // Try nearest entity of that type name
        for (Entity entity : world.getEntities()) {
            if (entity.getName().getString().equalsIgnoreCase(target)) {
                return entity;
            }
        }

        return null;
    }
}
