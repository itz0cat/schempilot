package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.util.ChatUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

public class GotoProcess implements PilotProcess {
    private final Goal goal;
    private final String label;
    private final PilotConfig config;
    private final PathExecutor pathExecutor;
    private boolean active = true;
    private boolean initialized = false;

    public GotoProcess(BlockPos target, PilotConfig config, PathExecutor pathExecutor) {
        this.goal = Goal.block(target);
        this.label = target.getX() + " " + target.getY() + " " + target.getZ();
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    public GotoProcess(int x, int z, PilotConfig config, PathExecutor pathExecutor) {
        this.goal = Goal.xz(x, z);
        this.label = x + " " + z;
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    @Override
    public String getName() {
        return "Goto (" + label + ")";
    }

    @Override
    public String getStatusText() {
        return "Pathing to " + label;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!initialized) {
            initialized = true;
            pathExecutor.setGoal(goal, mc, config.maxFallHeight);
        }
        if (mc.player != null && pathExecutor.isAtGoal(mc.player)) {
            ChatUtil.success("Arrived at " + label);
            active = false;
        }
    }

    @Override
    public void onStop() {
        active = false;
    }
}
