package com.itz0cat.schempilot.pathing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Collections;
import java.util.List;

public class PathExecutor {
    private List<BlockPos> path = Collections.emptyList();
    private int index = 0;
    private Goal goal;
    private int stuckTicks = 0;
    private Vec3d lastPos = Vec3d.ZERO;
    private int repathCooldown = 0;

    public void setGoal(Goal goal, MinecraftClient mc, int maxFall) {
        this.goal = goal;
        this.stuckTicks = 0;
        repath(mc, maxFall);
    }

    public void clear(InputOverride input) {
        this.path = Collections.emptyList();
        this.index = 0;
        this.goal = null;
        this.stuckTicks = 0;
        input.clear();
    }

    public boolean hasGoal() {
        return goal != null;
    }

    public boolean isAtGoal(ClientPlayerEntity player) {
        if (goal == null || player == null) {
            return false;
        }
        BlockPos pos = player.getBlockPos();
        return goal.isInGoal(pos.getX(), pos.getY(), pos.getZ());
    }

    public List<BlockPos> getPath() {
        return path;
    }

    public void tick(MinecraftClient mc, InputOverride input, int maxFall) {
        if (mc.player == null || mc.world == null || goal == null) {
            input.clear();
            return;
        }

        if (isAtGoal(mc.player)) {
            input.clear();
            return;
        }

        if (repathCooldown > 0) {
            repathCooldown--;
        }

        if (path.isEmpty() || index >= path.size()) {
            if (repathCooldown == 0) {
                repath(mc, maxFall);
            }
            if (path.isEmpty() || index >= path.size()) {
                input.clear();
                return;
            }
        }

        // Advance waypoints if already close
        Vec3d playerPos = new Vec3d(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        while (index < path.size()) {
            BlockPos wp = path.get(index);
            double dx = (wp.getX() + 0.5) - playerPos.x;
            double dz = (wp.getZ() + 0.5) - playerPos.z;
            double dy = Math.abs(wp.getY() - playerPos.y);
            if ((dx * dx + dz * dz) < 0.32 && dy < 1.1) {
                index++;
            } else {
                break;
            }
        }

        if (index >= path.size()) {
            if (!isAtGoal(mc.player) && repathCooldown == 0) {
                repath(mc, maxFall);
            }
            input.clear();
            return;
        }

        // Stuck detection
        if (playerPos.squaredDistanceTo(lastPos) < 0.002) {
            stuckTicks++;
            if (stuckTicks > 25 && repathCooldown == 0) {
                repath(mc, maxFall);
                stuckTicks = 0;
            }
        } else {
            stuckTicks = 0;
        }
        lastPos = playerPos;

        BlockPos target = path.get(index);
        double tx = target.getX() + 0.5;
        double tz = target.getZ() + 0.5;
        double dx = tx - playerPos.x;
        double dz = tz - playerPos.z;

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        mc.player.setYaw(targetYaw);

        boolean needJump = target.getY() > Math.floor(playerPos.y) + 0.25
            || mc.player.isTouchingWater()
            || (mc.player.horizontalCollision && mc.player.isOnGround());
        boolean sprint = !needJump && (dx * dx + dz * dz) > 2.2 && !mc.player.isSneaking();

        input.setMove(true, needJump, sprint, false);
    }

    private void repath(MinecraftClient mc, int maxFall) {
        if (mc.player == null || mc.world == null || goal == null) {
            return;
        }
        repathCooldown = 15;
        ClientWorldView view = new ClientWorldView(mc.world);
        BlockPos start = mc.player.getBlockPos();
        List<BlockPos> found = AStarPathfinder.findPath(view, start, goal, maxFall, 8000);
        this.path = found;
        this.index = found.size() > 1 ? 1 : 0;
    }
}
