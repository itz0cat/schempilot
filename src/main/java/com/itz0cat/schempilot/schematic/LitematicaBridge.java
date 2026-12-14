package com.itz0cat.schempilot.schematic;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reflection bridge to Litematica's runtime SchematicPlacementManager.
 * Never triggers auto-build; only reads active placement bounds and blocks.
 */
public final class LitematicaBridge {
    private LitematicaBridge() {
    }

    public static boolean isLitematicaLoaded() {
        return FabricLoader.getInstance().isModLoaded("litematica");
    }

    public static List<SchematicData> getActivePlacements() {
        if (!isLitematicaLoaded()) {
            return Collections.emptyList();
        }
        List<SchematicData> result = new ArrayList<>();
        try {
            Class<?> dataManagerCls = Class.forName("fi.dy.masa.litematica.data.DataManager");
            Method getPlacementMgr = dataManagerCls.getMethod("getSchematicPlacementManager");
            Object placementMgr = getPlacementMgr.invoke(null);
            if (placementMgr == null) {
                return result;
            }

            Method getAll = placementMgr.getClass().getMethod("getAllSchematicsPlacements");
            Object rawList = getAll.invoke(placementMgr);
            if (!(rawList instanceof Collection<?> placements)) {
                return result;
            }

            for (Object placement : placements) {
                if (placement == null) continue;
                boolean enabled = (boolean) placement.getClass().getMethod("isEnabled").invoke(placement);
                if (!enabled) continue;

                String name = String.valueOf(placement.getClass().getMethod("getName").invoke(placement));
                BlockPos origin = (BlockPos) placement.getClass().getMethod("getOrigin").invoke(placement);
                Object schematic = placement.getClass().getMethod("getSchematic").invoke(placement);
                if (origin == null || schematic == null) continue;

                SchematicData data = extractFromLitematicaSchematic(name, origin, schematic);
                if (data != null && data.getTotalBlocks() > 0) {
                    result.add(data);
                }
            }
        } catch (Throwable ignored) {
        }
        return result;
    }

    private static SchematicData extractFromLitematicaSchematic(String name, BlockPos origin, Object schematic) {
        try {
            Method getAreas = schematic.getClass().getMethod("getAreas");
            Object rawAreas = getAreas.invoke(schematic);
            if (!(rawAreas instanceof Map<?, ?> areas)) {
                return null;
            }

            Method getSubRegion = schematic.getClass().getMethod("getSubRegionContainer", String.class);
            Map<BlockPos, BlockState> worldBlocks = new LinkedHashMap<>();

            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

            for (Map.Entry<?, ?> entry : areas.entrySet()) {
                String regionName = String.valueOf(entry.getKey());
                Object box = entry.getValue();
                if (box == null) continue;

                BlockPos pos1 = (BlockPos) box.getClass().getMethod("getPos1").invoke(box);
                BlockPos pos2 = (BlockPos) box.getClass().getMethod("getPos2").invoke(box);
                if (pos1 == null || pos2 == null) continue;

                Object container = getSubRegion.invoke(schematic, regionName);
                if (container == null) continue;

                Method getSize = container.getClass().getMethod("getSize");
                net.minecraft.util.math.Vec3i size = (net.minecraft.util.math.Vec3i) getSize.invoke(container);
                Method getState = container.getClass().getMethod("get", int.class, int.class, int.class);

                int rMinX = Math.min(pos1.getX(), pos2.getX());
                int rMinY = Math.min(pos1.getY(), pos2.getY());
                int rMinZ = Math.min(pos1.getZ(), pos2.getZ());

                for (int y = 0; y < size.getY(); y++) {
                    for (int z = 0; z < size.getZ(); z++) {
                        for (int x = 0; x < size.getX(); x++) {
                            BlockState state = (BlockState) getState.invoke(container, x, y, z);
                            if (state == null || state.isAir()) continue;

                            int wx = origin.getX() + rMinX + x;
                            int wy = origin.getY() + rMinY + y;
                            int wz = origin.getZ() + rMinZ + z;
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
                return null;
            }
            return new SchematicData(
                name,
                new BlockPos(minX, minY, minZ),
                (maxX - minX) + 1,
                (maxY - minY) + 1,
                (maxZ - minZ) + 1,
                worldBlocks
            );
        } catch (Throwable ignored) {
            return null;
        }
    }
}
