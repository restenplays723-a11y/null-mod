package com.swift.nullmod.item;

import com.swift.nullmod.NullMod;
import com.swift.nullmod.entity.NullEntityBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

public class TotemOfNullItem extends Item {
    public TotemOfNullItem(Settings settings) {
        super(settings.maxCount(1));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        HitResult hitResult = raycast(world, user);

        if (hitResult.getType() == HitResult.Type.MISS) {
            return ActionResult.PASS;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        if (hitResult instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            if (target instanceof NullEntityBase nullEntity) {
                // Bind this null to the player holding the totem
                nullEntity.setBoundTo(user.getUuid());
                nullEntity.setCommander(user.isSneaking());

                NbtCompound tag = stack.getOrCreateNbt();
                tag.putUuid("BoundTo", user.getUuid());
                tag.putInt("BoundCount", tag.getInt("BoundCount") + 1);

                user.sendMessage(Text.literal("Bound null entity " + nullEntity.getUuid().toString())
                    .formatted(Formatting.AQUA), true);
                world.sendEntityStatus(nullEntity, (byte) 43); // bound status effect
                return ActionResult.SUCCESS;
            }
        } else if (hitResult instanceof BlockHitResult blockHit) {
            BlockPos pos = blockHit.getBlockPos();
            if (world.getBlockState(pos).getBlock() instanceof com.swift.nullmod.block.NullForgeBlock) {
                return ActionResult.PASS; // let the forge block handle its own interaction
            }
        }

        return ActionResult.PASS;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        return ActionResult.PASS;
    }

    public static UUID getBoundTo(ItemStack stack) {
        NbtCompound tag = stack.getNbt();
        return tag != null && tag.containsUuid("BoundTo") ? tag.getUuid("BoundTo") : null;
    }

    public static void setBoundTo(ItemStack stack, UUID uuid) {
        NbtCompound tag = stack.getOrCreateNbt();
        tag.putUuid("BoundTo", uuid);
    }

    public static int getBoundCount(ItemStack stack) {
        NbtCompound tag = stack.getNbt();
        return tag != null ? tag.getInt("BoundCount") : 0;
    }

    public static void clearBinding(ItemStack stack) {
        NbtCompound tag = stack.getNbt();
        if (tag != null) {
            tag.remove("BoundTo");
            tag.remove("BoundCount");
        }
    }

    private HitResult raycast(World world, PlayerEntity user) {
        double reach = 6.0;
        Vec3d eyePos = user.getEyePos();
        Vec3d look = user.getRotationVec(1.0f);
        Vec3d end = eyePos.add(look.x * reach, look.y * reach, look.z * reach);
        return world.raycast(new net.minecraft.util.math.Box(eyePos.x, eyePos.y, eyePos.z, eyePos.x, eyePos.y, eyePos.z),
            eyePos, end, net.minecraft.block.BlockCollisionContext.getRaycast(world, eyePos, end));
    }
}
