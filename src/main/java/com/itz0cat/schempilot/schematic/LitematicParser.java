package com.itz0cat.schempilot.schematic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class LitematicParser {
    private LitematicParser() {
    }

    public static SchematicData parse(Path file, BlockPos worldOrigin) throws IOException {
        NbtCompound root;
        try (InputStream in = Files.newInputStream(file)) {
            root = NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes());
        }

        NbtCompound metadata = root.getCompoundOrEmpty("Metadata");
        String name = metadata.getString("Name", file.getFileName().toString());
        NbtCompound regions = root.getCompoundOrEmpty("Regions");

        Map<BlockPos, BlockState> worldBlocks = new LinkedHashMap<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (String regionName : regions.getKeys()) {
            NbtCompound region = regions.getCompoundOrEmpty(regionName);
            NbtCompound posTag = region.getCompoundOrEmpty("Position");
            NbtCompound sizeTag = region.getCompoundOrEmpty("Size");

            int rx = posTag.getInt("x", 0);
            int ry = posTag.getInt("y", 0);
            int rz = posTag.getInt("z", 0);

            int sx = sizeTag.getInt("x", 0);
            int sy = sizeTag.getInt("y", 0);
            int sz = sizeTag.getInt("z", 0);

            int absX = Math.abs(sx);
            int absY = Math.abs(sy);
            int absZ = Math.abs(sz);
            if (absX == 0 || absY == 0 || absZ == 0) {
                continue;
            }

            int offX = sx < 0 ? rx + sx + 1 : rx;
            int offY = sy < 0 ? ry + sy + 1 : ry;
            int offZ = sz < 0 ? rz + sz + 1 : rz;

            List<BlockState> palette = parsePalette(region.getListOrEmpty("BlockStatePalette"));
            long[] packed = region.getLongArray("BlockStates").orElse(new long[0]);

            int bitsPerEntry = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.size() - 1)));
            int volume = absX * absY * absZ;
            int[] indices = decodePackedIndices(packed, bitsPerEntry, volume);

            for (int y = 0; y < absY; y++) {
                for (int z = 0; z < absZ; z++) {
                    for (int x = 0; x < absX; x++) {
                        int idx = (y * absZ + z) * absX + x;
                        int paletteIdx = indices[idx];
                        if (paletteIdx < 0 || paletteIdx >= palette.size()) {
                            continue;
                        }
                        BlockState state = palette.get(paletteIdx);
                        if (state.isAir()) {
                            continue;
                        }
                        int wx = worldOrigin.getX() + offX + x;
                        int wy = worldOrigin.getY() + offY + y;
                        int wz = worldOrigin.getZ() + offZ + z;
                        worldBlocks.put(new BlockPos(wx, wy, wz), state);

                        if (wx < minX) minX = wx;
                        if (wy < minY) minY = wy;
                        if (wz < minZ) minZ = wz;
                        if (wx > maxX) maxX = wx;
                        if (wy > maxY) maxY = wy;
                        if (wz > maxZ) maxZ = wz;
                    }
                }
            }
        }

        if (minX == Integer.MAX_VALUE) {
            return new SchematicData(name, worldOrigin, 1, 1, 1, worldBlocks);
        }
        BlockPos normalizedOrigin = new BlockPos(minX, minY, minZ);
        return new SchematicData(
            name,
            normalizedOrigin,
            (maxX - minX) + 1,
            (maxY - minY) + 1,
            (maxZ - minZ) + 1,
            worldBlocks
        );
    }

    /**
     * Decodes Litematica's bit-packed 64-bit long array (entries may span 64-bit word boundaries).
     */
    public static int[] decodePackedIndices(long[] data, int bitsPerEntry, int volume) {
        int[] out = new int[volume];
        if (data == null || data.length == 0 || bitsPerEntry <= 0) {
            return out;
        }
        long mask = (1L << bitsPerEntry) - 1L;
        for (int i = 0; i < volume; i++) {
            long bitIndex = (long) i * bitsPerEntry;
            int startLong = (int) (bitIndex >>> 6);
            int bitOffset = (int) (bitIndex & 63L);
            if (startLong >= data.length) {
                break;
            }
            long value = (data[startLong] >>> bitOffset);
            if (bitOffset + bitsPerEntry > 64 && startLong + 1 < data.length) {
                int bitsFromNext = (bitOffset + bitsPerEntry) - 64;
                long nextPart = data[startLong + 1] & ((1L << bitsFromNext) - 1L);
                value |= (nextPart << (64 - bitOffset));
            }
            out[i] = (int) (value & mask);
        }
        return out;
    }

    private static List<BlockState> parsePalette(NbtList list) {
        List<BlockState> palette = new ArrayList<>(list.size());
        for (NbtElement el : list) {
            if (!(el instanceof NbtCompound entry)) {
                palette.add(Blocks.AIR.getDefaultState());
                continue;
            }
            String blockName = entry.getString("Name", "minecraft:air");
            Identifier id = Identifier.tryParse(blockName);
            Block block = id != null ? Registries.BLOCK.get(id) : Blocks.AIR;
            BlockState state = block.getDefaultState();

            NbtCompound props = entry.getCompoundOrEmpty("Properties");
            for (String propKey : props.getKeys()) {
                Property<?> property = block.getStateManager().getProperty(propKey);
                if (property != null) {
                    state = applyProperty(state, property, props.getString(propKey, ""));
                }
            }
            palette.add(state);
        }
        return palette;
    }

    private static <T extends Comparable<T>> BlockState applyProperty(BlockState state, Property<T> prop, String value) {
        Optional<T> parsed = prop.parse(value);
        return parsed.map(t -> state.with(prop, t)).orElse(state);
    }
}
