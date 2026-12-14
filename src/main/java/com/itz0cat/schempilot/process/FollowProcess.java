package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.util.ChatUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

public class FollowProcess implements PilotProcess {
    private final String targetName;
    private final PilotConfig config;
    private final PathExecutor pathExecutor;
    private boolean active = true;
    private int updateTicks = 0;

    public FollowProcess(String targetName, PilotConfig config, PathExecutor pathExecutor) {
        this.targetName = targetName;
        this.config = config;
        this.pathExecutor = pathExecutor;
    }

    @Override
    public String getName() {
        return "Follow (" + targetName + ")";
    }

    @Override
    public String getStatusText() {
        return "Following " + targetName;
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
        if (updateTicks++ % 10 != 0) {
            return;
        }
        PlayerEntity target = null;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player && p.getName().getString().equalsIgnoreCase(targetName)) {
                target = p;
                break;
            }
        }
        if (target == null) {
            ChatUtil.warn("Player '" + targetName + "' not in render distance.");
            return;
        }
        pathExecutor.setGoal(Goal.near(target.getBlockPos(), 2.5), mc, config.maxFallHeight);
    }

    @Override
    public void onStop() {
        active = false;
    }
}
