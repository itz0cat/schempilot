package com.itz0cat.schempilot.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public final class InventoryHelper {
    private InventoryHelper() {
    }

    public static int countItem(PlayerInventory inv, Item item) {
        if (inv == null || item == null) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean selectItemInHotbar(MinecraftClient mc, Item item) {
        if (mc.player == null || mc.interactionManager == null || item == null) {
            return false;
        }
        PlayerInventory inv = mc.player.getInventory();

        // Check hotbar slots 0..8
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                inv.setSelectedSlot(i);
                return true;
            }
        }

        // Search main inventory 9..35 and swap with slot 8 (or current selected)
        for (int i = 9; i < 36; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                int targetHotbar = inv.getSelectedSlot();
                if (targetHotbar < 0 || targetHotbar > 8) {
                    targetHotbar = 0;
                }
                ScreenHandler handler = mc.player.playerScreenHandler;
                mc.interactionManager.clickSlot(handler.syncId, i, targetHotbar, SlotActionType.SWAP, mc.player);
                return true;
            }
        }
        return false;
    }

    public static int findBestToolSlot(PlayerInventory inv, net.minecraft.block.BlockState state) {
        int bestSlot = -1;
        float bestSpeed = 1.0f;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            float speed = stack.getMiningSpeedMultiplier(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = i;
            }
        }
        return bestSlot;
    }
}
