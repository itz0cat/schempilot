package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

public class ExploreProcess implements PilotProcess {
    private final PilotConfig config;
    private final PathExecutor pathExecutor;
    private boolean active = true;
    private int ring = 1;
    private int corner = 0;
    private BlockPos origin;
    private BlockPos currentTarget;

    public ExploreProcess(PilotConfig config, PathExecutor pathExecutor) {
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    @Override
    public String getName() {
        return "Explore";
    }

    @Override
    public String getStatusText() {
        return "Ring " + ring;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) {
            return;
        }
        if (origin == null) {
            origin = mc.player.getBlockPos();
        }
        if (currentTarget == null || pathExecutor.isAtGoal(mc.player)) {
            int d = ring * 32;
            int dx = (corner == 0 || corner == 3) ? d : -d;
            int dz = (corner == 0 || corner == 1) ? d : -d;
            currentTarget = origin.add(dx, 0, dz);
            corner = (corner + 1) % 4;
            if (corner == 0) {
                ring++;
            }
            pathExecutor.setGoal(Goal.xz(currentTarget.getX(), currentTarget.getZ()), mc, config.maxFallHeight);
        }
    }

    @Override
    public void onStop() {
        active = false;
    }
}
