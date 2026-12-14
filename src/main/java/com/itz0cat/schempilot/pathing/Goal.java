package com.itz0cat.schempilot.pathing;

import net.minecraft.util.math.BlockPos;

public interface Goal {
    boolean isInGoal(int x, int y, int z);

    double heuristic(int x, int y, int z);

    static Goal block(BlockPos pos) {
        return new GoalBlock(pos.getX(), pos.getY(), pos.getZ());
    }

    static Goal near(BlockPos pos, double range) {
        return new GoalNear(pos.getX(), pos.getY(), pos.getZ(), range);
    }

    static Goal xz(int x, int z) {
        return new GoalXZ(x, z);
    }

    record GoalBlock(int gx, int gy, int gz) implements Goal {
        @Override
        public boolean isInGoal(int x, int y, int z) {
            return x == gx && y == gy && z == gz;
        }

        @Override
        public double heuristic(int x, int y, int z) {
            return Math.abs(x - gx) + Math.abs(y - gy) * 1.5 + Math.abs(z - gz);
        }
    }

    record GoalNear(int gx, int gy, int gz, double range) implements Goal {
        @Override
        public boolean isInGoal(int x, int y, int z) {
            double dx = x - gx;
            double dy = y - gy;
            double dz = z - gz;
            return (dx * dx + dy * dy + dz * dz) <= range * range;
        }

        @Override
        public double heuristic(int x, int y, int z) {
            double dx = x - gx;
            double dy = y - gy;
            double dz = z - gz;
            return Math.max(0.0, Math.sqrt(dx * dx + dy * dy + dz * dz) - range);
        }
    }

    record GoalXZ(int gx, int gz) implements Goal {
        @Override
        public boolean isInGoal(int x, int y, int z) {
            return x == gx && z == gz;
        }

        @Override
        public double heuristic(int x, int y, int z) {
            return Math.hypot(x - gx, z - gz);
        }
    }
}
