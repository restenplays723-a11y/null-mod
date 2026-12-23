package com.swift.nullmod.entity;

import com.mojang.datafixers.util.Pair;
import com.swift.nullmod.NullMod;
import com.swift.nullmod.item.ModItems;
import com.swift.nullmod.network.ModPackets;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.FollowTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.WanderFarGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.LocalDifficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public abstract class NullEntityBase extends MobEntity {
    public static final TrackedData<Byte> FLAGS = DataTracker.registerData(NullEntityBase.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<UUID> BOUND_TO = DataTracker.registerData(NullEntityBase.class, TrackedDataHandlerRegistry.UUID);

    // Flag bits
    public static final byte FLAG_BOUND = 0x01;
    public static final byte FLAG_STASIS = 0x02;
    public static final byte FLAG_HOSTILE = 0x04;
    public static final byte FLAG_COMMANDER = 0x08;

    // Hive-mind registry: bound owner UUID -> list of controlled null entities
    private static final ConcurrentHashMap<UUID, List<UUID>> CONTROLLED_NULLS = new ConcurrentHashMap<>();

    private int orderCooldown = 0;
    private int stasisTicksRemaining = 0;
    private BlockPos stasisPos;

    protected NullEntityBase(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new LookAroundGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.add(3, new WanderFarGoal(this, 0.6));
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        this.dataTracker.startTracking(FLAGS, (byte) 0);
        this.dataTracker.startTracking(BOUND_TO, null);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getWorld().isClient()) {
            return;
        }

        if (orderCooldown > 0) {
            orderCooldown--;
        }

        // Handle stasis state
        if (isInStasis()) {
            if (stasisTicksRemaining > 0) {
                stasisTicksRemaining--;
                this.freezeMovement();
                this.setInvulnerable(true);
                this.velocityModified = true;
                // Spawn null particles
                if (this.getRandom().nextInt(5) == 0) {
                    this.getWorld().spawnParticles(ParticleTypes.PORTAL,
                        this.getX(), this.getY() + 1.0, this.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
                }
                if (stasisTicksRemaining <= 0) {
                    setStasis(false, 0);
                }
            } else {
                setStasis(false, 0);
            }
        } else {
            this.setInvulnerable(false);
        }

        // Hive-mind order processing
        UUID boundOwner = getBoundTo();
        if (boundOwner != null && !isInStasis()) {
            // If bound owner is dead or offline, go hostile
            if (getWorld() instanceof ServerWorld serverWorld) {
                LivingEntity owner = serverWorld.getPlayerByUuid(boundOwner);
                if (owner == null || !owner.isAlive()) {
                    setHostile(true);
                    setBoundTo(null);
                }
            }
        }
    }

    private void freezeMovement() {
        this.setVelocity(0, 0, 0);
        this.velocityModified = true;
        // Don't let AI goals move us
        this.navigation.stop();
    }

    // --- Binding / Totem control ---

    public boolean isBound() {
        return (this.dataTracker.get(FLAGS) & FLAG_BOUND) != 0;
    }

    public void setBound(boolean bound) {
        byte flags = this.dataTracker.get(FLAGS);
        if (bound) {
            this.dataTracker.set(FLAGS, (byte) (flags | FLAG_BOUND));
        } else {
            this.dataTracker.set(FLAGS, (byte) (flags & ~FLAG_BOUND));
        }
    }

    public UUID getBoundTo() {
        return this.dataTracker.get(BOUND_TO);
    }

    public void setBoundTo(UUID uuid) {
        this.dataTracker.set(BOUND_TO, uuid);
        if (uuid != null) {
            setBound(true);
            CONTROLLED_NULLS.computeIfAbsent(uuid, k -> new ArrayList<>()).add(this.getUuid());
        } else {
            setBound(false);
            // Remove from any owner's list
            CONTROLLED_NULLS.values().forEach(list -> list.remove(this.getUuid()));
        }
    }

    // --- Stasis ---

    public boolean isInStasis() {
        return (this.dataTracker.get(FLAGS) & FLAG_STASIS) != 0;
    }

    public void setStasis(boolean stasis, int ticks) {
        byte flags = this.dataTracker.get(FLAGS);
        if (stasis) {
            this.dataTracker.set(FLAGS, (byte) (flags | FLAG_STASIS));
            this.stasisTicksRemaining = ticks;
            this.stasisPos = this.getBlockPos();
            this.getWorld().sendEntityStatus(this, (byte) 42); // custom status for stasis effect
        } else {
            this.dataTracker.set(FLAGS, (byte) (flags & ~FLAG_STASIS));
            this.stasisTicksRemaining = 0;
            this.stasisPos = null;
        }
    }

    public int getStasisTicksRemaining() {
        return stasisTicksRemaining;
    }

    // --- Hostile ---

    public boolean isHostile() {
        return (this.dataTracker.get(FLAGS) & FLAG_HOSTILE) != 0;
    }

    public void setHostile(boolean hostile) {
        byte flags = this.dataTracker.get(FLAGS);
        if (hostile) {
            this.dataTracker.set(FLAGS, (byte) (flags | FLAG_HOSTILE));
        } else {
            this.dataTracker.set(FLAGS, (byte) (flags & ~FLAG_HOSTILE));
        }
    }

    // --- Commander flag ---

    public boolean isCommander() {
        return (this.dataTracker.get(FLAGS) & FLAG_COMMANDER) != 0;
    }

    public void setCommander(boolean commander) {
        byte flags = this.dataTracker.get(FLAGS);
        if (commander) {
            this.dataTracker.set(FLAGS, (byte) (flags | FLAG_COMMANDER));
        } else {
            this.dataTracker.set(FLAGS, (byte) (flags & ~FLAG_COMMANDER));
        }
    }

    // --- Order execution ---

    public void executeOrder(String order, LivingEntity target) {
        if (isInStasis() || !isBound()) {
            return;
        }

        switch (order) {
            case "follow" -> {
                setHostile(false);
                // Clear wander, target owner (handled by AI; here we just set state)
            }
            case "stay" -> {
                setHostile(false);
                this.navigation.stop();
            }
            case "attack" -> {
                setHostile(true);
                if (target != null) {
                    this.setTarget(target);
                }
            }
            case "wander" -> {
                setHostile(false);
                this.navigation.stop();
            }
            case "stasis" -> {
                setStasis(true, 600); // 30 seconds default
            }
            case "return" -> {
                setBoundTo(null);
                setHostile(true);
            }
        }
    }

    // --- Static hive-mind access ---

    public static List<UUID> getControlledBy(UUID ownerUuid) {
        return CONTROLLED_NULLS.getOrDefault(ownerUuid, List.of());
    }

    public static void releaseAll(UUID ownerUuid) {
        List<UUID> nulls = CONTROLLED_NULLS.remove(ownerUuid);
        if (nulls != null) {
            for (UUID uuid : nulls) {
                // Entities will be found and released on next tick via boundTo check
            }
        }
    }

    public static void onServerTick(ServerWorld world) {
        // Clean up stale entries and apply bound-owner logic
        CONTROLLED_NULLS.entrySet().removeIf(entry -> {
            // Keep entry if owner still exists online
            return world.getPlayerByUuid(entry.getKey()) == null;
        });
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() == ModItems.TOTEM_OF_NULL) {
            if (!this.getWorld().isClient()) {
                // Bind this null to the player holding the totem
                this.setBoundTo(player.getUuid());
                this.setCommander(player.isSneaking());
                if (!player.isCreative()) {
                    stack.damage(1, player, p -> p.sendToolBreakStatus(hand));
                }
                player.sendMessage(Text.literal("Bound null entity " + this.getUuid()), true);
                this.getWorld().sendEntityStatus(this, (byte) 43); // bound effect
            }
            return ActionResult.SUCCESS;
        }
        return super.interactMob(player, hand);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("NullBound", isBound());
        UUID bound = getBoundTo();
        if (bound != null) {
            nbt.putUuid("BoundTo", bound);
        }
        nbt.putBoolean("NullHostile", isHostile());
        nbt.putBoolean("NullCommander", isCommander());
        nbt.putBoolean("NullStasis", isInStasis());
        nbt.putInt("StasisTicks", getStasisTicksRemaining());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setBound(nbt.getBoolean("NullBound"));
        if (nbt.containsUuid("BoundTo")) {
            setBoundTo(nbt.getUuid("BoundTo"));
        }
        setHostile(nbt.getBoolean("NullHostile"));
        setCommander(nbt.getBoolean("NullCommander"));
        if (nbt.getBoolean("NullStasis")) {
            setStasis(true, nbt.getInt("StasisTicks"));
        }
    }

    @Override
    public EntityData initialize(ServerWorld world, LocalDifficulty difficulty, SpawnReason spawnReason,
                                  net.minecraft.entity.EntityData entityData, NbtCompound entityNbt) {
        // Nulls spawn unbound by default
        return super.initialize(world, difficulty, spawnReason, entityData, entityNbt);
    }

    @Override
    public void onDeath(DamageSource source) {
        UUID bound = getBoundTo();
        if (bound != null) {
            CONTROLLED_NULLS.values().forEach(list -> list.remove(this.getUuid()));
        }
        super.onDeath(source);
    }
}
