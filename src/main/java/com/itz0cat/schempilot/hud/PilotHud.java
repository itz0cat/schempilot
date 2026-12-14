package com.itz0cat.schempilot.hud;

import com.itz0cat.schempilot.SchemPilotClient;
import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.process.PilotProcess;
import com.itz0cat.schempilot.process.ProcessManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class PilotHud {
    private PilotHud() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        SchemPilotClient client = SchemPilotClient.getInstance();
        if (client == null || !client.getConfig().showHud) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) {
            return;
        }

        ProcessManager pm = client.getProcessManager();
        PilotProcess active = pm.getActiveProcess();
        PilotConfig cfg = client.getConfig();

        String title = active == null
            ? "SchemPilot: IDLE (Press B or #build)"
            : (pm.isPaused() ? "SchemPilot: PAUSED - " + active.getName() : "SchemPilot: " + active.getName());
        String line2 = active != null ? active.getStatusText() : "Auto-build on load: DISABLED";
        String line3 = cfg.hasChest()
            ? String.format("Material Chest: %d, %d, %d", cfg.chestX, cfg.chestY, cfg.chestZ)
            : "Material Chest: NOT SET (#chest x y z)";

        int x = 8;
        int y = 8;
        int w = Math.max(mc.textRenderer.getWidth(title),
            Math.max(mc.textRenderer.getWidth(line2), mc.textRenderer.getWidth(line3))) + 14;
        int h = 38;

        context.fill(x, y, x + w, y + h, 0xAA0F172A);
        context.fill(x, y, x + 2, y + h, active != null ? 0xFF38BDF8 : 0xFF64748B);

        context.drawTextWithShadow(mc.textRenderer, title, x + 6, y + 5, active != null ? 0x38BDF8 : 0xE2E8F0);
        context.drawTextWithShadow(mc.textRenderer, line2, x + 6, y + 16, 0xCBD5E1);
        context.drawTextWithShadow(mc.textRenderer, line3, x + 6, y + 27, cfg.hasChest() ? 0x4ADE80 : 0xFBBF24);
    }
}
