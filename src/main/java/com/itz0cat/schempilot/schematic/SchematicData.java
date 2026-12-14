package com.itz0cat.schempilot.schematic;

import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SchematicData {
    private final String name;
    private final BlockPos origin;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    // Keyed by world BlockPos
    private final Map<BlockPos, BlockState> blocks;
    private final Map<Integer, List<BlockPos>> byLayer;

    public SchematicData(String name, BlockPos origin, int sizeX, int sizeY, int sizeZ, Map<BlockPos, BlockState> worldBlocks) {
        this.name = name;
        this.origin = origin;
        this.sizeX = Math.max(1, sizeX);
        this.sizeY = Math.max(1, sizeY);
        this.sizeZ = Math.max(1, sizeZ);
        this.blocks = Collections.unmodifiableMap(new LinkedHashMap<>(worldBlocks));
        this.byLayer = new LinkedHashMap<>();
        for (BlockPos pos : this.blocks.keySet()) {
            this.byLayer.computeIfAbsent(pos.getY(), k -> new ArrayList<>()).add(pos);
        }
    }

    public String getName() {
        return name;
    }

    public BlockPos getOrigin() {
        return origin;
    }

    public int getSizeX() {
        return sizeX;
    }

    public int getSizeY() {
        return sizeY;
    }

    public int getSizeZ() {
        return sizeZ;
    }

    public int getMinWorldY() {
        return origin.getY();
    }

    public int getMaxWorldY() {
        return origin.getY() + sizeY - 1;
    }

    public int getMinX() {
        return origin.getX();
    }

    public int getMinZ() {
        return origin.getZ();
    }

    public int getMaxX() {
        return origin.getX() + sizeX - 1;
    }

    public int getMaxZ() {
        return origin.getZ() + sizeZ - 1;
    }

    public int getTotalBlocks() {
        return blocks.size();
    }

    public BlockState getDesiredState(BlockPos worldPos) {
        return blocks.get(worldPos);
    }

    public List<BlockPos> getLayerPositions(int worldY) {
        return byLayer.getOrDefault(worldY, Collections.emptyList());
    }

    public List<BlockPos> getMissingInLayer(int worldY, ClientWorld world) {
        List<BlockPos> layer = getLayerPositions(worldY);
        if (layer.isEmpty() || world == null) {
            return Collections.emptyList();
        }
        List<BlockPos> missing = new ArrayList<>();
        for (BlockPos pos : layer) {
            BlockState desired = blocks.get(pos);
            if (desired == null || desired.isAir()) {
                continue;
            }
            BlockState current = world.getBlockState(pos);
            if (!current.getBlock().equals(desired.getBlock())) {
                missing.add(pos);
            }
        }
        return missing;
    }

    public int countPlaced(ClientWorld world) {
        if (world == null) {
            return 0;
        }
        int placed = 0;
        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            if (world.getBlockState(entry.getKey()).getBlock().equals(entry.getValue().getBlock())) {
                placed++;
            }
        }
        return placed;
    }
}
