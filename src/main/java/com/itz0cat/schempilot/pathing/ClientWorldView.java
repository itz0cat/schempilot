package com.itz0cat.schempilot.pathing;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;

public class ClientWorldView implements WorldView {
    private final ClientWorld world;

    public ClientWorldView(ClientWorld world) {
        this.world = world;
    }

    @Override
    public boolean isPassable(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return true;
        }
        return state.getCollisionShape(world, pos).isEmpty() && !isDangerous(x, y, z);
    }

    @Override
    public boolean isSolid(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = world.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(world, pos).isEmpty();
    }

    @Override
    public boolean isLiquid(int x, int y, int z) {
        BlockState state = world.getBlockState(new BlockPos(x, y, z));
        return !state.getFluidState().isEmpty() && !state.isOf(Blocks.LAVA);
    }

    @Override
    public boolean isDangerous(int x, int y, int z) {
        BlockState state = world.getBlockState(new BlockPos(x, y, z));
        return state.isOf(Blocks.LAVA)
            || state.isOf(Blocks.FIRE)
            || state.isOf(Blocks.SOUL_FIRE)
            || state.isOf(Blocks.CAMPFIRE)
            || state.isOf(Blocks.SOUL_CAMPFIRE)
            || state.isOf(Blocks.MAGMA_BLOCK)
            || state.isOf(Blocks.CACTUS)
            || state.isOf(Blocks.SWEET_BERRY_BUSH);
    }

    @Override
    public boolean isClimbable(int x, int y, int z) {
        BlockState state = world.getBlockState(new BlockPos(x, y, z));
        return state.isIn(BlockTags.CLIMBABLE);
    }
}
