package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.Goal;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.schematic.SchematicData;
import com.itz0cat.schempilot.util.BlockInteractionHelper;
import com.itz0cat.schempilot.util.ChatUtil;
import com.itz0cat.schempilot.util.InventoryHelper;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SchematicBuildProcess implements PilotProcess {
    public enum State {
        BUILDING_LAYER,
        GO_TO_CHEST,
        OPEN_CHEST,
        RESTOCK_CHEST,
        RETURN_TO_BUILD,
        DONE
    }

    private final SchematicData schematic;
    private final PilotConfig config;
    private final PathExecutor pathExecutor;

    private State state = State.BUILDING_LAYER;
    private boolean active = true;
    private int currentY;
    private BlockPos currentTarget;
    private BlockPos returnPos;
    private Item neededItem;
    private int actionCooldown = 0;
    private int waitTicks = 0;
    private int totalPlacedCache = 0;

    public SchematicBuildProcess(SchematicData schematic, PilotConfig config, PathExecutor pathExecutor) {
        this.schematic = schematic;
        this.config = config;
        this.pathExecutor = pathExecutor;
        this.currentY = schematic.getMinWorldY();
    }

    @Override
    public String getName() {
        return "SchemBuild (" + schematic.getName() + ")";
    }

    @Override
    public String getStatusText() {
        int total = Math.max(1, schematic.getTotalBlocks());
        int pct = Math.min(100, (totalPlacedCache * 100) / total);
        return String.format("%s | Y=%d/%d | %d%%", state.name(), currentY, schematic.getMaxWorldY(), pct);
    }

    @Override
    public boolean isActive() {
        return active;
    }

    public int getCurrentY() {
        return currentY;
    }

    public State getState() {
        return state;
    }

    public SchematicData getSchematic() {
        return schematic;
    }

    @Override
    public void onStop() {
        active = false;
        pathExecutor.clear(com.itz0cat.schempilot.SchemPilotClient.getInstance().getInputOverride());
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!active || mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        if (actionCooldown > 0) {
            actionCooldown--;
        }
        totalPlacedCache = schematic.countPlaced(mc.world);

        switch (state) {
            case BUILDING_LAYER -> tickBuildLayer(mc);
            case GO_TO_CHEST -> tickGoToChest(mc);
            case OPEN_CHEST -> tickOpenChest(mc);
            case RESTOCK_CHEST -> tickRestockChest(mc);
            case RETURN_TO_BUILD -> tickReturnToBuild(mc);
            case DONE -> active = false;
        }
    }

    private void tickBuildLayer(MinecraftClient mc) {
        // Advance strictly layer by layer (minY -> maxY)
        List<BlockPos> missing = schematic.getMissingInLayer(currentY, mc.world);
        while (missing.isEmpty() && currentY < schematic.getMaxWorldY()) {
            currentY++;
            missing = schematic.getMissingInLayer(currentY, mc.world);
            if (!missing.isEmpty()) {
                ChatUtil.info("Layer Y=" + currentY + " (" + missing.size() + " blocks remaining)");
            }
        }

        if (missing.isEmpty() && currentY >= schematic.getMaxWorldY()) {
            ChatUtil.success("Schematic '" + schematic.getName() + "' completed!");
            state = State.DONE;
            active = false;
            return;
        }

        // Pick nearest missing block in current layer
        BlockPos playerPos = mc.player.getBlockPos();
        if (currentTarget == null || !missing.contains(currentTarget)) {
            currentTarget = missing.stream()
                .min(Comparator.comparingDouble(p -> p.getSquaredDistance(playerPos)))
                .orElse(null);
            if (currentTarget == null) {
                return;
            }
            pathExecutor.setGoal(Goal.near(currentTarget, 3.8), mc, config.maxFallHeight);
        }

        BlockState desired = schematic.getDesiredState(currentTarget);
        if (desired == null || desired.isAir()) {
            currentTarget = null;
            return;
        }

        Item item = desired.getBlock().asItem();
        if (item == Items.AIR) {
            // Unplaceable technical block, skip
            currentTarget = null;
            return;
        }

        // Check inventory for required block; if out, go restock at material chest!
        if (InventoryHelper.countItem(mc.player.getInventory(), item) == 0) {
            BlockPos chest = config.getChestPos();
            if (chest == null) {
                ChatUtil.error("Material chest not set! Run #chest <x> <y> <z> and #resume.");
                com.itz0cat.schempilot.SchemPilotClient.getInstance().getProcessManager().setPaused(true);
                return;
            }
            this.neededItem = item;
            this.returnPos = playerPos;
            this.state = State.GO_TO_CHEST;
            this.waitTicks = 0;
            ChatUtil.warn("Out of " + item.getName().getString() + " — heading to material chest at "
                + chest.getX() + " " + chest.getY() + " " + chest.getZ());
            pathExecutor.setGoal(Goal.near(chest, 3.0), mc, config.maxFallHeight);
            return;
        }

        double distSq = currentTarget.getSquaredDistance(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        if (distSq <= 18.0) {
            // Within reach: place block
            if (actionCooldown == 0) {
                if (!mc.world.getBlockState(currentTarget).isReplaceable()) {
                    if (config.allowBreak) {
                        BlockInteractionHelper.mineBlock(mc, currentTarget);
                    }
                    return;
                }
                if (InventoryHelper.selectItemInHotbar(mc, item)) {
                    if (BlockInteractionHelper.placeBlock(mc, currentTarget)) {
                        actionCooldown = Math.max(1, config.buildDelayTicks);
                        currentTarget = null;
                    }
                }
            }
        } else if (!pathExecutor.hasGoal()) {
            pathExecutor.setGoal(Goal.near(currentTarget, 3.5), mc, config.maxFallHeight);
        }
    }

    private void tickGoToChest(MinecraftClient mc) {
        BlockPos chest = config.getChestPos();
        if (chest == null) {
            state = State.BUILDING_LAYER;
            return;
        }
        double distSq = chest.getSquaredDistance(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ());
        if (distSq <= 12.25) {
            pathExecutor.clear(com.itz0cat.schempilot.SchemPilotClient.getInstance().getInputOverride());
            state = State.OPEN_CHEST;
            waitTicks = 0;
        }
    }

    private void tickOpenChest(MinecraftClient mc) {
        if (mc.currentScreen instanceof HandledScreen<?>) {
            state = State.RESTOCK_CHEST;
            waitTicks = 0;
            return;
        }
        if (waitTicks % 15 == 0) {
            BlockPos chest = config.getChestPos();
            if (chest != null) {
                BlockInteractionHelper.openContainer(mc, chest);
            }
        }
        waitTicks++;
        if (waitTicks > 100) {
            ChatUtil.error("Could not open material chest! Check coords with #chest <x> <y> <z>.");
            com.itz0cat.schempilot.SchemPilotClient.getInstance().getProcessManager().setPaused(true);
            waitTicks = 0;
        }
    }

    private void tickRestockChest(MinecraftClient mc) {
        ScreenHandler handler = mc.player.currentScreenHandler;
        int containerSlots = getContainerSlotCount(handler);
        if (containerSlots <= 0) {
            state = State.OPEN_CHEST;
            return;
        }

        if (waitTicks < 5) {
            waitTicks++;
            return;
        }

        // Collect all items needed for the current Y layer so we restock efficiently
        Set<Item> layerItems = new HashSet<>();
        if (neededItem != null) {
            layerItems.add(neededItem);
        }
        for (BlockPos pos : schematic.getMissingInLayer(currentY, mc.world)) {
            BlockState st = schematic.getDesiredState(pos);
            if (st != null && !st.isAir()) {
                Item it = st.getBlock().asItem();
                if (it != Items.AIR) {
                    layerItems.add(it);
                }
            }
        }

        int pulledNeeded = 0;
        int totalClicks = 0;
        for (int i = 0; i < containerSlots && totalClicks < 8; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            if (layerItems.contains(stack.getItem())) {
                mc.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                totalClicks++;
                if (stack.getItem() == neededItem) {
                    pulledNeeded += stack.getCount();
                }
            }
        }

        mc.player.closeHandledScreen();

        if (neededItem != null && InventoryHelper.countItem(mc.player.getInventory(), neededItem) == 0 && pulledNeeded == 0) {
            ChatUtil.error("Material chest is out of " + neededItem.getName().getString() + "! Refill chest and run #resume.");
            com.itz0cat.schempilot.SchemPilotClient.getInstance().getProcessManager().setPaused(true);
            state = State.OPEN_CHEST;
            return;
        }

        ChatUtil.success("Restocked materials! Returning to build layer Y=" + currentY + ".");
        state = State.RETURN_TO_BUILD;
        if (returnPos != null) {
            pathExecutor.setGoal(Goal.near(returnPos, 3.0), mc, config.maxFallHeight);
        }
    }

    private void tickReturnToBuild(MinecraftClient mc) {
        if (returnPos == null || pathExecutor.isAtGoal(mc.player)
            || mc.player.getBlockPos().getSquaredDistance(returnPos) <= 16.0) {
            pathExecutor.clear(com.itz0cat.schempilot.SchemPilotClient.getInstance().getInputOverride());
            state = State.BUILDING_LAYER;
            currentTarget = null;
        }
    }

    private static int getContainerSlotCount(ScreenHandler handler) {
        if (handler instanceof GenericContainerScreenHandler g) {
            return g.getRows() * 9;
        }
        if (handler instanceof ShulkerBoxScreenHandler) {
            return 27;
        }
        int total = handler.slots.size();
        return total > 36 ? total - 36 : 0;
    }
}
