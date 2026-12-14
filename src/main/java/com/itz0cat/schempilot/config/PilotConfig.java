package com.itz0cat.schempilot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class PilotConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean hasChest = false;
    public int chestX = 0;
    public int chestY = 64;
    public int chestZ = 0;

    public String commandPrefix = "#";
    public int buildDelayTicks = 2;
    public int restockDelayTicks = 2;
    public boolean allowBreak = true;
    public boolean allowPlace = true;
    public int maxFallHeight = 3;
    public boolean showHud = true;

    public Map<String, int[]> waypoints = new LinkedHashMap<>();

    private transient Path configPath;

    public static PilotConfig load(Path configDir) {
        Path file = configDir.resolve("schempilot.json");
        PilotConfig cfg = new PilotConfig();
        if (Files.exists(file)) {
            try {
                String json = Files.readString(file);
                PilotConfig loaded = GSON.fromJson(json, PilotConfig.class);
                if (loaded != null) {
                    cfg = loaded;
                }
            } catch (Exception ignored) {
            }
        }
        if (cfg.waypoints == null) {
            cfg.waypoints = new LinkedHashMap<>();
        }
        if (cfg.commandPrefix == null || cfg.commandPrefix.isEmpty()) {
            cfg.commandPrefix = "#";
        }
        cfg.configPath = file;
        cfg.save();
        return cfg;
    }

    public void save() {
        if (configPath == null) {
            return;
        }
        try {
            Files.createDirectories(configPath.getParent());
            Files.writeString(configPath, GSON.toJson(this));
        } catch (IOException ignored) {
        }
    }

    public boolean hasChest() {
        return hasChest;
    }

    public BlockPos getChestPos() {
        return hasChest ? new BlockPos(chestX, chestY, chestZ) : null;
    }

    public void setChestPos(BlockPos pos) {
        if (pos == null) {
            this.hasChest = false;
        } else {
            this.hasChest = true;
            this.chestX = pos.getX();
            this.chestY = pos.getY();
            this.chestZ = pos.getZ();
        }
        save();
    }

    public void addWaypoint(String name, BlockPos pos) {
        waypoints.put(name.toLowerCase(), new int[]{pos.getX(), pos.getY(), pos.getZ()});
        save();
    }

    public BlockPos getWaypoint(String name) {
        int[] coords = waypoints.get(name.toLowerCase());
        if (coords == null || coords.length != 3) {
            return null;
        }
        return new BlockPos(coords[0], coords[1], coords[2]);
    }

    public boolean removeWaypoint(String name) {
        boolean removed = waypoints.remove(name.toLowerCase()) != null;
        if (removed) {
            save();
        }
        return removed;
    }
}
