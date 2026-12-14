package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.util.BlockInteractionHelper;
import com.itz0cat.schempilot.util.ChatUtil;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

public class MineProcess implements PilotProcess {
    private final Block targetBlock;
    private final PilotConfig config;
    private final PathExecutor pathExecutor;
    private boolean active = true;
    private BlockPos currentTarget;
    private int minedCount = 0;
    private int rescanTicks = 0;

    public MineProcess(Block targetBlock, PilotConfig config, PathExecutor pathExecutor) {
        this.targetBlock = targetBlock;
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    @Override
    public String getName() {
        return "Mine (" + Registries.BLOCK.getId(targetBlock).getPath() + ")";
    }

    @Override
    public String getStatusText() {
        return "Mined: " + minedCount;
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
        if (currentTarget != null && !mc.world.getBlockState(currentTarget).isOf(targetBlock)) {
            minedCount++;
            currentTarget = null;
        }

        if (currentTarget == null) {
            if (rescanTicks > 0) {
                rescanTicks--;
                return;
            }
            currentTarget = findNearest(mc, 32);
            if (currentTarget == null) {
                rescanTicks = 20;
                ChatUtil.warn("No " + Registries.BLOCK.getId(targetBlock).getPath() + " found within 32 blocks.");
                active = false;
                return;
            }
            pathExecutor.setGoal(Goal.near(currentTarget, 3.5), mc, config.maxFallHeight);
        }

        double distSq = currentTarget.getSquaredDistance(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        if (distSq <= 16.0) {
            BlockInteractionHelper.mineBlock(mc, currentTarget);
        }
    }

    private BlockPos findNearest(MinecraftClient mc, int radius) {
        BlockPos origin = mc.player.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dy = -radius / 2; dy <= radius / 2; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = origin.add(dx, dy, dz);
                    if (mc.world.getBlockState(p).isOf(targetBlock)) {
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
