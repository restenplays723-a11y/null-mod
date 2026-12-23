package com.swift.nullmod.block;

import com.swift.nullmod.NullMod;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Objects;

public class NullForgeBlockEntity extends BlockEntity {
    private boolean active = false;
    private int activeTicks = 0;

    public NullForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.NULL_FORGE_BLOCK_ENTITY, pos, state);
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
        markDirty();
    }

    public int getActiveTicks() {
        return activeTicks;
    }

    public void setActiveTicks(int activeTicks) {
        this.activeTicks = activeTicks;
        markDirty();
    }

    @Override
    public void tick() {
        super.tick();
        if (active && activeTicks > 0) {
            activeTicks--;
            if (activeTicks <= 0) {
                active = false;
                markDirty();
                if (world != null) {
                    world.updateListeners(pos, getCachedState(), getCachedState(), 3);
                }
            }
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        nbt.putBoolean("Active", active);
        nbt.putInt("ActiveTicks", activeTicks);
    }

    @Override
    public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        this.active = nbt.getBoolean("Active");
        this.activeTicks = nbt.getInt("ActiveTicks");
    }
}
