package com.itz0cat.schempilot;

import com.itz0cat.schempilot.pathing.AStarPathfinder;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.WorldView;
import com.itz0cat.schempilot.schematic.LitematicParser;
import com.itz0cat.schempilot.schematic.SchematicScanner;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SchemPilotTests {

    @Test
    void decodesLitematicaBitPackedIndicesAcrossWordBoundary() {
        // 3 bits per entry, 22 entries = 66 bits -> spans 2 longs!
        long[] packed = new long[2];
        int[] expected = new int[22];
        for (int i = 0; i < 22; i++) {
            expected[i] = i % 7;
            long bitIdx = (long) i * 3;
            int word = (int) (bitIdx >>> 6);
            int off = (int) (bitIdx & 63L);
            packed[word] |= ((long) expected[i]) << off;
            if (off + 3 > 64) {
                packed[word + 1] |= ((long) expected[i]) >>> (64 - off);
            }
        }
        int[] decoded = LitematicParser.decodePackedIndices(packed, 3, 22);
        assertArrayEquals(expected, decoded);
    }

    @Test
    void detects2x2ChunkIntersectionCorrectly() {
        BlockPos player = new BlockPos(10, 64, 10); // Chunk (0,0), local (10,10) -> 2x2 chunks [0..1, 0..1] = [0..31, 0..31]
        assertTrue(SchematicScanner.intersects2x2Chunks(player, 20, 20, 25, 25));
        assertTrue(SchematicScanner.intersects2x2Chunks(player, -5, -5, 2, 2));
        assertFalse(SchematicScanner.intersects2x2Chunks(player, 40, 40, 50, 50));
        assertFalse(SchematicScanner.intersects2x2Chunks(player, -20, -20, -1, -1));
    }

    @Test
    void aStarFindsPathAroundWallAndUpStep() {
        Set<BlockPos> solids = new HashSet<>();
        // Floor y=63 from x=0..10, z=0..10
        for (int x = 0; x <= 10; x++) {
            for (int z = 0; z <= 10; z++) {
                solids.add(new BlockPos(x, 63, z));
            }
        }
        // Wall at x=3, z=0..5, y=64..66
        for (int z = 0; z <= 5; z++) {
            solids.add(new BlockPos(3, 64, z));
            solids.add(new BlockPos(3, 65, z));
            solids.add(new BlockPos(3, 66, z));
        }
        // Raised platform at x=8, y=64, z=2
        solids.add(new BlockPos(8, 64, 2));

        WorldView mockWorld = new WorldView() {
            @Override
            public boolean isPassable(int x, int y, int z) {
                return !solids.contains(new BlockPos(x, y, z));
            }

            @Override
            public boolean isSolid(int x, int y, int z) {
                return solids.contains(new BlockPos(x, y, z));
            }

            @Override
            public boolean isLiquid(int x, int y, int z) {
                return false;
            }

            @Override
            public boolean isDangerous(int x, int y, int z) {
                return false;
            }

            @Override
            public boolean isClimbable(int x, int y, int z) {
                return false;
            }
        };

        List<BlockPos> path = AStarPathfinder.findPath(
            mockWorld,
            new BlockPos(1, 64, 2),
            Goal.block(new BlockPos(8, 65, 2)),
            3,
            2000
        );
        assertFalse(path.isEmpty());
        assertEquals(new BlockPos(8, 65, 2), path.get(path.size() - 1));
    }
}
