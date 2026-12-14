package com.itz0cat.schempilot.pathing;

public interface WorldView {
    boolean isPassable(int x, int y, int z);

    boolean isSolid(int x, int y, int z);

    boolean isLiquid(int x, int y, int z);

    boolean isDangerous(int x, int y, int z);

    boolean isClimbable(int x, int y, int z);

    default boolean canStandAt(int x, int y, int z) {
        return isPassable(x, y, z)
            && isPassable(x, y + 1, z)
            && !isDangerous(x, y, z)
            && !isDangerous(x, y + 1, z)
            && (isSolid(x, y - 1, z) || isLiquid(x, y, z) || isClimbable(x, y, z));
    }
}
