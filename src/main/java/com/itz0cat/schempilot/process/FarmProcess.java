package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.util.BlockInteractionHelper;
import com.itz0cat.schempilot.util.InventoryHelper;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

public class FarmProcess implements PilotProcess {
    private final PilotConfig config;
    private final PathExecutor pathExecutor;
    private boolean active = true;
    private BlockPos targetCrop;
    private BlockPos replantPos;
    private Item replantSeed;
    private int harvested = 0;

    public FarmProcess(PilotConfig config, PathExecutor pathExecutor) {
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    @Override
    public String getName() {
        return "Farm";
    }

    @Override
    public String getStatusText() {
        return "Harvested: " + harvested;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            return;
        }
        if (replantPos != null && replantSeed != null) {
            if (mc.world.getBlockState(replantPos).isAir() && InventoryHelper.selectItemInHotbar(mc, replantSeed)) {
                BlockInteractionHelper.placeBlock(mc, replantPos);
            }
            replantPos = null;
            replantSeed = null;
            return;
        }

        if (targetCrop != null && !isMatureCrop(mc.world.getBlockState(targetCrop))) {
            harvested++;
            targetCrop = null;
        }

        if (targetCrop == null) {
            targetCrop = findNearestMatureCrop(mc, 20);
            if (targetCrop == null) {
                return;
            }
            pathExecutor.setGoal(Goal.near(targetCrop, 3.0), mc, config.maxFallHeight);
        }

        if (targetCrop.getSquaredDistance(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ()) <= 14.0) {
            BlockState st = mc.world.getBlockState(targetCrop);
            replantSeed = seedFor(st.getBlock());
            replantPos = targetCrop;
            BlockInteractionHelper.mineBlock(mc, targetCrop);
        }
    }

    private static boolean isMatureCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMature(state);
    }

    private static Item seedFor(Block block) {
        if (block == Blocks.WHEAT) return Items.WHEAT_SEEDS;
        if (block == Blocks.CARROTS) return Items.CARROT;
        if (block == Blocks.POTATOES) return Items.POTATO;
        if (block == Blocks.BEETROOTS) return Items.BEETROOT_SEEDS;
        return null;
    }

    private BlockPos findNearestMatureCrop(MinecraftClient mc, int r) {
        BlockPos origin = mc.player.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dy = -3; dy <= 3; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = origin.add(dx, dy, dz);
                    if (isMatureCrop(mc.world.getBlockState(p))) {
                        double d = p.getSquaredDistance(origin);
                        if (d < bestDist) {
                            bestDist = d;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }

    @Override
    public void onStop() {
        active = false;
    }
}
