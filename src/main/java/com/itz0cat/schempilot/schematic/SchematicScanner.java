package com.itz0cat.schempilot.schematic;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

public final class SchematicScanner {
    private SchematicScanner() {
    }

    public record ScanResult(List<SchematicData> candidates) {
        public boolean isEmpty() {
            return candidates.isEmpty();
        }

        public boolean isSingle() {
            return candidates.size() == 1;
        }

        public boolean hasMultiple() {
            return candidates.size() > 1;
        }

        public SchematicData single() {
            return candidates.get(0);
        }
    }

    /**
     * Checks whether a schematic bounding box intersects the 2x2 chunk region (32x32 blocks)
     * surrounding the player's current position.
     */
    public static boolean intersects2x2Chunks(BlockPos playerPos, int minX, int minZ, int maxX, int maxZ) {
        int playerChunkX = Math.floorDiv(playerPos.getX(), 16);
        int playerChunkZ = Math.floorDiv(playerPos.getZ(), 16);

        int localX = Math.floorMod(playerPos.getX(), 16);
        int localZ = Math.floorMod(playerPos.getZ(), 16);

        int startChunkX = localX < 8 ? playerChunkX - 1 : playerChunkX;
        int startChunkZ = localZ < 8 ? playerChunkZ - 1 : playerChunkZ;

        int boxMinX = startChunkX * 16;
        int boxMaxX = (startChunkX + 2) * 16 - 1;
        int boxMinZ = startChunkZ * 16;
        int boxMaxZ = (startChunkZ + 2) * 16 - 1;

        return maxX >= boxMinX && minX <= boxMaxX && maxZ >= boxMinZ && minZ <= boxMaxZ;
    }

    public static ScanResult scan2x2Chunks(BlockPos playerPos, SchematicManager manager) {
        List<SchematicData> all = new ArrayList<>();
        all.addAll(LitematicaBridge.getActivePlacements());
        all.addAll(manager.getLoadedSchematics());

        List<SchematicData> nearby = new ArrayList<>();
        for (SchematicData data : all) {
            if (intersects2x2Chunks(playerPos, data.getMinX(), data.getMinZ(), data.getMaxX(), data.getMaxZ())) {
                nearby.add(data);
            }
        }
        return new ScanResult(nearby);
    }
}
