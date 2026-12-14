package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.util.BlockInteractionHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class TunnelProcess implements PilotProcess {
    private final int width;
    private final int height;
    private final PilotConfig config;
    private final PathExecutor pathExecutor;
    private boolean active = true;
    private Direction dir;
    private BlockPos anchor;
    private int step = 0;

    public TunnelProcess(int width, int height, PilotConfig config, PathExecutor pathExecutor) {
        this.width = Math.max(1, Math.min(5, width));
        this.height = Math.max(2, Math.min(5, height));
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    @Override
    public String getName() {
        return "Tunnel (" + width + "x" + height + ")";
    }

    @Override
    public String getStatusText() {
        return "Depth: " + step + " blocks";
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
        if (dir == null || anchor == null) {
            dir = mc.player.getHorizontalFacing();
            anchor = mc.player.getBlockPos();
        }

        BlockPos sliceBase = anchor.offset(dir, step);
        Direction right = dir.rotateYClockwise();
        int halfW = width / 2;

        for (int y = 0; y < height; y++) {
            for (int w = -halfW; w <= halfW; w++) {
                if (width % 2 == 0 && w == halfW) continue;
                BlockPos target = sliceBase.offset(right, w).up(y);
                if (!mc.world.getBlockState(target).isAir()) {
                    if (target.getSquaredDistance(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ()) > 16.0) {
                        pathExecutor.setGoal(Goal.near(sliceBase, 1.5), mc, config.maxFallHeight);
                        return;
                    }
                    BlockInteractionHelper.mineBlock(mc, target);
                    return;
                }
            }
        }

        step++;
        pathExecutor.setGoal(Goal.block(anchor.offset(dir, Math.max(0, step - 1))), mc, config.maxFallHeight);
    }

    @Override
    public void onStop() {
        active = false;
    }
}
