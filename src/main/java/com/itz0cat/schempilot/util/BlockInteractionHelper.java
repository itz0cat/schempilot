package com.itz0cat.schempilot.util;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class BlockInteractionHelper {
    private BlockInteractionHelper() {
    }

    public static void lookAt(MinecraftClient mc, Vec3d target) {
        if (mc.player == null) {
            return;
        }
        Vec3d eyes = mc.player.getEyePos();
        double dx = target.x - eyes.x;
        double dy = target.y - eyes.y;
        double dz = target.z - eyes.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        mc.player.setYaw(yaw);
        mc.player.setPitch(pitch);
    }

    public static boolean placeBlock(MinecraftClient mc, BlockPos targetPos) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return false;
        }
        if (!mc.world.getBlockState(targetPos).isReplaceable()) {
            return false;
        }

        // Try placing against an adjacent solid neighbor first
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = targetPos.offset(dir);
            BlockState neighborState = mc.world.getBlockState(neighbor);
            if (!neighborState.isAir() && !neighborState.isReplaceable()) {
                Direction placeFace = dir.getOpposite();
                Vec3d hitVec = Vec3d.ofCenter(neighbor).add(
                    placeFace.getOffsetX() * 0.5,
                    placeFace.getOffsetY() * 0.5,
                    placeFace.getOffsetZ() * 0.5
                );
                lookAt(mc, hitVec);
                BlockHitResult hit = new BlockHitResult(hitVec, placeFace, neighbor, false);
                ActionResult res = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
                if (res.isAccepted()) {
                    mc.player.swingHand(Hand.MAIN_HAND);
                    return true;
                }
            }
        }

        // Fallback: air-place / click target center directly (works on servers/creative or against replaceable)
        Vec3d center = Vec3d.ofCenter(targetPos);
        lookAt(mc, center);
        BlockHitResult hit = new BlockHitResult(center, Direction.UP, targetPos, false);
        ActionResult res = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        if (res.isAccepted()) {
            mc.player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    public static boolean openContainer(MinecraftClient mc, BlockPos pos) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return false;
        }
        Vec3d center = Vec3d.ofCenter(pos);
        lookAt(mc, center);
        BlockHitResult hit = new BlockHitResult(center, Direction.UP, pos, false);
        ActionResult res = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        if (res.isAccepted()) {
            mc.player.swingHand(Hand.MAIN_HAND);
            return true;
        }
        return false;
    }

    public static void mineBlock(MinecraftClient mc, BlockPos pos) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        BlockState state = mc.world.getBlockState(pos);
        if (state.isAir()) {
            return;
        }
        int bestTool = InventoryHelper.findBestToolSlot(mc.player.getInventory(), state);
        if (bestTool >= 0) {
            mc.player.getInventory().setSelectedSlot(bestTool);
        }
        lookAt(mc, Vec3d.ofCenter(pos));
        mc.interactionManager.updateBlockBreakingProgress(pos, Direction.UP);
        mc.player.swingHand(Hand.MAIN_HAND);
    }
}
