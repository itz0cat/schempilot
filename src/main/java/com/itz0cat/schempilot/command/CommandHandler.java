package com.itz0cat.schempilot.command;

import com.itz0cat.schempilot.SchemPilotClient;
import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.process.ExploreProcess;
import com.itz0cat.schempilot.process.FarmProcess;
import com.itz0cat.schempilot.process.FollowProcess;
import com.itz0cat.schempilot.process.GotoProcess;
import com.itz0cat.schempilot.process.MineProcess;
import com.itz0cat.schempilot.process.ProcessManager;
import com.itz0cat.schempilot.process.SchematicBuildProcess;
import com.itz0cat.schempilot.process.TunnelProcess;
import com.itz0cat.schempilot.schematic.SchematicData;
import com.itz0cat.schempilot.schematic.SchematicManager;
import com.itz0cat.schempilot.schematic.SchematicScanner;
import com.itz0cat.schempilot.util.ChatUtil;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CommandHandler {
    private final SchemPilotClient client;
    private List<SchematicData> lastMultiCandidates = new ArrayList<>();

    public CommandHandler(SchemPilotClient client) {
        this.client = client;
    }

    public void registerBrigadier() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("sp")
                .executes(ctx -> {
                    printHelp();
                    return 1;
                })
                .then(ClientCommandManager.argument("cmd", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        execute(StringArgumentType.getString(ctx, "cmd"));
                        return 1;
                    }))
            )
        );
    }

    public boolean handleChatMessage(String rawMessage) {
        String prefix = client.getConfig().commandPrefix;
        if (rawMessage == null || !rawMessage.startsWith(prefix)) {
            return true;
        }
        String body = rawMessage.substring(prefix.length()).trim();
        execute(body);
        return false; // Cancel sending to server
    }

    public void execute(String raw) {
        if (raw == null || raw.isEmpty()) {
            printHelp();
            return;
        }
        String[] parts = raw.trim().split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);

        switch (cmd) {
            case "help", "h" -> printHelp();
            case "build", "b" -> startBuildFlow();
            case "schem", "schematic", "litematica" -> handleSchem(parts);
            case "chest" -> handleChest(parts);
            case "goto" -> handleGoto(parts);
            case "mine" -> handleMine(parts);
            case "follow" -> handleFollow(parts);
            case "farm" -> startFarm();
            case "tunnel" -> handleTunnel(parts);
            case "explore" -> startExplore();
            case "wp", "waypoint" -> handleWaypoint(parts);
            case "pause" -> client.getProcessManager().setPaused(true);
            case "resume" -> client.getProcessManager().setPaused(false);
            case "stop", "cancel" -> client.getProcessManager().stop();
            case "set" -> handleSet(parts);
            default -> ChatUtil.error("Unknown command '" + cmd + "'. Type #help for commands.");
        }
    }

    public void startBuildFlow() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            return;
        }

        PilotConfig cfg = client.getConfig();
        SchematicManager schemMgr = client.getSchematicManager();

        // 1. Check 2x2 chunk region around the player
        SchematicScanner.ScanResult scan = SchematicScanner.scan2x2Chunks(mc.player.getBlockPos(), schemMgr);

        SchematicData target = null;
        SchematicData explicit = schemMgr.getSelectedSchematic();

        if (scan.isEmpty()) {
            if (explicit != null) {
                target = explicit;
            } else {
                ChatUtil.warn("No schematic found in the 2x2 chunk area around you!");
                ChatUtil.info("Load a schematic in Litematica OR run: #schem list / #schem load <file>");
                return;
            }
        } else if (scan.hasMultiple()) {
            if (explicit != null && scan.candidates().contains(explicit)) {
                target = explicit;
            } else {
                lastMultiCandidates = scan.candidates();
                ChatUtil.error("Multiple schematics (" + scan.candidates().size() + ") detected in 2x2 chunk area!");
                ChatUtil.warn("Load or select ONLY ONE schematic at a time before building:");
                for (int i = 0; i < scan.candidates().size(); i++) {
                    SchematicData d = scan.candidates().get(i);
                    String info = d.getSizeX() + "x" + d.getSizeY() + "x" + d.getSizeZ() + " @ "
                        + d.getOrigin().getX() + "," + d.getOrigin().getY() + "," + d.getOrigin().getZ();
                    ChatUtil.clickableSchematicChoice(i + 1, d.getName(), info, "/sp schem select " + (i + 1));
                }
                ChatUtil.info("Or run: #schem select <number>");
                return;
            }
        } else {
            target = scan.single();
        }

        // 2. Prompt for material chest coordinates if not set
        if (!cfg.hasChest()) {
            ChatUtil.warn("Material chest coordinates are NOT set!");
            ChatUtil.info("Input chest coords before building: #chest <x> <y> <z>");
            ChatUtil.clickableCommand("[Set Chest to Target Block]", "/sp chest here",
                "Look at your material chest and click to set coordinates", Formatting.AQUA);
            return;
        }

        // 3. Start strict layer-by-layer build
        ProcessManager pm = client.getProcessManager();
        SchematicBuildProcess build = new SchematicBuildProcess(target, cfg, pm.getPathExecutor());
        pm.start(build);
        ChatUtil.success("Started layer-by-layer build: " + target.getName()
            + " (Y=" + target.getMinWorldY() + ".." + target.getMaxWorldY()
            + ", Chest=" + cfg.chestX + "," + cfg.chestY + "," + cfg.chestZ + ")");
    }

    private void handleSchem(String[] parts) {
        MinecraftClient mc = MinecraftClient.getInstance();
        SchematicManager mgr = client.getSchematicManager();
        if (parts.length < 2) {
            ChatUtil.info("Usage: #schem <scan|list|load <file>|select <n>|unload|build>");
            return;
        }
        switch (parts[1].toLowerCase(Locale.ROOT)) {
            case "build" -> startBuildFlow();
            case "scan" -> {
                if (mc.player == null) return;
                SchematicScanner.ScanResult res = SchematicScanner.scan2x2Chunks(mc.player.getBlockPos(), mgr);
                if (res.isEmpty()) {
                    ChatUtil.warn("0 schematics found in 2x2 chunk area.");
                } else {
                    lastMultiCandidates = res.candidates();
                    ChatUtil.info("Found " + res.candidates().size() + " schematic(s) in 2x2 chunks:");
                    for (int i = 0; i < res.candidates().size(); i++) {
                        SchematicData d = res.candidates().get(i);
                        ChatUtil.info((i + 1) + ". " + d.getName() + " (" + d.getTotalBlocks() + " blocks)");
                    }
                }
            }
            case "list" -> {
                List<Path> files = mgr.listAvailableFiles();
                if (files.isEmpty()) {
                    ChatUtil.warn("No .litematic files found in " + mgr.getSchematicsDir());
                } else {
                    ChatUtil.info("Available .litematic files:");
                    for (int i = 0; i < files.size(); i++) {
                        String fname = files.get(i).getFileName().toString();
                        ChatUtil.clickableCommand((i + 1) + ". " + fname + " [Load]", "/sp schem load " + fname,
                            "Load " + fname + " at your current position (will NOT auto-build)", Formatting.AQUA);
                    }
                }
            }
            case "load" -> {
                if (mc.player == null || parts.length < 3) {
                    ChatUtil.warn("Usage: #schem load <filename.litematic>");
                    return;
                }
                String fileName = String.join(" ", java.util.Arrays.copyOfRange(parts, 2, parts.length));
                Path file = mgr.getSchematicsDir().resolve(fileName);
                try {
                    SchematicData loaded = mgr.loadFile(file, mc.player.getBlockPos());
                    ChatUtil.success("Loaded '" + loaded.getName() + "' (" + loaded.getTotalBlocks()
                        + " blocks). Auto-build is OFF — run #build when ready.");
                } catch (Exception e) {
                    ChatUtil.error("Failed to load schematic: " + e.getMessage());
                }
            }
            case "select" -> {
                if (parts.length < 3) {
                    ChatUtil.warn("Usage: #schem select <index>");
                    return;
                }
                try {
                    int idx = Integer.parseInt(parts[2]);
                    if (lastMultiCandidates.isEmpty() && mc.player != null) {
                        lastMultiCandidates = SchematicScanner.scan2x2Chunks(mc.player.getBlockPos(), mgr).candidates();
                    }
                    if (idx < 1 || idx > lastMultiCandidates.size()) {
                        ChatUtil.error("Invalid index. Run #schem scan first.");
                        return;
                    }
                    mgr.selectSingleFrom(lastMultiCandidates, idx);
                    ChatUtil.success("Selected single schematic: " + mgr.getSelectedSchematic().getName()
                        + ". Run #build to start.");
                } catch (NumberFormatException e) {
                    ChatUtil.error("Invalid number: " + parts[2]);
                }
            }
            case "unload" -> {
                mgr.unloadAll();
                ChatUtil.info("Unloaded SchemPilot schematics.");
            }
            default -> ChatUtil.warn("Usage: #schem <scan|list|load <file>|select <n>|unload|build>");
        }
    }

    private void handleChest(String[] parts) {
        MinecraftClient mc = MinecraftClient.getInstance();
        PilotConfig cfg = client.getConfig();
        if (parts.length == 2 && parts[1].equalsIgnoreCase("clear")) {
            cfg.setChestPos(null);
            ChatUtil.info("Cleared material chest coordinates.");
            return;
        }
        if (parts.length == 2 && parts[1].equalsIgnoreCase("here")) {
            if (mc.crosshairTarget instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = bhr.getBlockPos();
                cfg.setChestPos(pos);
                ChatUtil.success("Material chest set to " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            } else if (mc.player != null) {
                BlockPos pos = mc.player.getBlockPos();
                cfg.setChestPos(pos);
                ChatUtil.success("Material chest set to player pos " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            }
            return;
        }
        if (parts.length >= 4) {
            try {
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                cfg.setChestPos(new BlockPos(x, y, z));
                ChatUtil.success("Material chest set to " + x + " " + y + " " + z + ". Run #build to start!");
                return;
            } catch (NumberFormatException ignored) {
            }
        }
        ChatUtil.warn("Usage: #chest <x> <y> <z> | #chest here | #chest clear");
    }

    private void handleGoto(String[] parts) {
        ProcessManager pm = client.getProcessManager();
        try {
            if (parts.length == 3) {
                int x = Integer.parseInt(parts[1]);
                int z = Integer.parseInt(parts[2]);
                pm.start(new GotoProcess(x, z, client.getConfig(), pm.getPathExecutor()));
                ChatUtil.info("Pathing to X=" + x + " Z=" + z);
            } else if (parts.length >= 4) {
                int x = Integer.parseInt(parts[1]);
                int y = Integer.parseInt(parts[2]);
                int z = Integer.parseInt(parts[3]);
                pm.start(new GotoProcess(new BlockPos(x, y, z), client.getConfig(), pm.getPathExecutor()));
                ChatUtil.info("Pathing to " + x + " " + y + " " + z);
            } else {
                ChatUtil.warn("Usage: #goto <x> <z> or #goto <x> <y> <z>");
            }
        } catch (NumberFormatException e) {
            ChatUtil.error("Invalid coordinates.");
        }
    }

    private void handleMine(String[] parts) {
        if (parts.length < 2) {
            ChatUtil.warn("Usage: #mine <block_id>");
            return;
        }
        String rawId = parts[1].contains(":") ? parts[1] : "minecraft:" + parts[1];
        Identifier id = Identifier.tryParse(rawId.toLowerCase(Locale.ROOT));
        Block block = id != null ? Registries.BLOCK.get(id) : Blocks.AIR;
        if (block == Blocks.AIR) {
            ChatUtil.error("Unknown block: " + parts[1]);
            return;
        }
        ProcessManager pm = client.getProcessManager();
        pm.start(new MineProcess(block, client.getConfig(), pm.getPathExecutor()));
        ChatUtil.info("Mining " + id);
    }

    private void handleFollow(String[] parts) {
        if (parts.length < 2) {
            ChatUtil.warn("Usage: #follow <player>");
            return;
        }
        ProcessManager pm = client.getProcessManager();
        pm.start(new FollowProcess(parts[1], client.getConfig(), pm.getPathExecutor()));
        ChatUtil.info("Following " + parts[1]);
    }

    private void startFarm() {
        ProcessManager pm = client.getProcessManager();
        pm.start(new FarmProcess(client.getConfig(), pm.getPathExecutor()));
        ChatUtil.info("Started auto-farming nearby crops.");
    }

    private void handleTunnel(String[] parts) {
        int w = 1, h = 2;
        try {
            if (parts.length >= 2) w = Integer.parseInt(parts[1]);
            if (parts.length >= 3) h = Integer.parseInt(parts[2]);
        } catch (NumberFormatException ignored) {
        }
        ProcessManager pm = client.getProcessManager();
        pm.start(new TunnelProcess(w, h, client.getConfig(), pm.getPathExecutor()));
        ChatUtil.info("Tunneling " + w + "x" + h);
    }

    private void startExplore() {
        ProcessManager pm = client.getProcessManager();
        pm.start(new ExploreProcess(client.getConfig(), pm.getPathExecutor()));
        ChatUtil.info("Exploring chunks...");
    }

    private void handleWaypoint(String[] parts) {
        MinecraftClient mc = MinecraftClient.getInstance();
        PilotConfig cfg = client.getConfig();
        if (parts.length < 2) {
            ChatUtil.warn("Usage: #wp <add|goto|list|del> [name]");
            return;
        }
        switch (parts[1].toLowerCase(Locale.ROOT)) {
            case "add" -> {
                if (mc.player == null || parts.length < 3) return;
                cfg.addWaypoint(parts[2], mc.player.getBlockPos());
                ChatUtil.success("Saved waypoint '" + parts[2] + "'");
            }
            case "goto" -> {
                if (parts.length < 3) return;
                BlockPos pos = cfg.getWaypoint(parts[2]);
                if (pos == null) {
                    ChatUtil.error("Waypoint not found: " + parts[2]);
                    return;
                }
                ProcessManager pm = client.getProcessManager();
                pm.start(new GotoProcess(pos, cfg, pm.getPathExecutor()));
                ChatUtil.info("Pathing to waypoint '" + parts[2] + "'");
            }
            case "list" -> {
                if (cfg.waypoints.isEmpty()) {
                    ChatUtil.info("No waypoints saved.");
                } else {
                    cfg.waypoints.forEach((k, v) -> ChatUtil.info(k + ": " + v[0] + " " + v[1] + " " + v[2]));
                }
            }
            case "del", "remove" -> {
                if (parts.length >= 3 && cfg.removeWaypoint(parts[2])) {
                    ChatUtil.info("Removed waypoint '" + parts[2] + "'");
                }
            }
        }
    }

    private void handleSet(String[] parts) {
        if (parts.length < 3) {
            ChatUtil.warn("Usage: #set <buildDelay|maxFall|allowBreak|hud> <value>");
            return;
        }
        PilotConfig cfg = client.getConfig();
        switch (parts[1].toLowerCase(Locale.ROOT)) {
            case "builddelay" -> cfg.buildDelayTicks = Math.max(1, Integer.parseInt(parts[2]));
            case "maxfall" -> cfg.maxFallHeight = Math.max(1, Integer.parseInt(parts[2]));
            case "allowbreak" -> cfg.allowBreak = Boolean.parseBoolean(parts[2]);
            case "hud" -> cfg.showHud = Boolean.parseBoolean(parts[2]);
            default -> {
                ChatUtil.error("Unknown setting: " + parts[1]);
                return;
            }
        }
        cfg.save();
        ChatUtil.success("Updated " + parts[1] + " = " + parts[2]);
    }

    private void printHelp() {
        ChatUtil.info("=== SchemPilot Commands (# or /sp) ===");
        ChatUtil.info("#build - Scan 2x2 chunks, check chest, build layer-by-layer");
        ChatUtil.info("#chest <x> <y> <z> | here - Set material restock chest");
        ChatUtil.info("#schem <scan|list|load|select|unload> - Manage schematics");
        ChatUtil.info("#goto <x> [y] <z> | #mine <block> | #follow <player>");
        ChatUtil.info("#farm | #tunnel [w] [h] | #explore | #wp <add|goto|list|del>");
        ChatUtil.info("#pause | #resume | #stop | #set <key> <val>");
    }
}
