package com.itz0cat.schempilot.process;

import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.pathing.InputOverride;
import com.itz0cat.schempilot.pathing.PathExecutor;
import com.itz0cat.schempilot.util.ChatUtil;
import net.minecraft.client.MinecraftClient;

public class ProcessManager {
    private final PilotConfig config;
    private final InputOverride inputOverride;
    private final PathExecutor pathExecutor = new PathExecutor();

    private PilotProcess activeProcess;
    private boolean paused = false;

    public ProcessManager(PilotConfig config, InputOverride inputOverride) {
        this.config = config;
        this.inputOverride = inputOverride;
    }

    public PathExecutor getPathExecutor() {
        return pathExecutor;
    }

    public PilotProcess getActiveProcess() {
        return activeProcess;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        if (activeProcess == null) {
            this.paused = false;
            return;
        }
        this.paused = paused;
        if (paused) {
            inputOverride.clear();
            ChatUtil.warn("Paused " + activeProcess.getName() + ". Run #resume to continue.");
        } else {
            ChatUtil.success("Resumed " + activeProcess.getName() + ".");
        }
    }

    public void start(PilotProcess process) {
        stopQuietly();
        this.activeProcess = process;
        this.paused = false;
    }

    public void stop() {
        if (activeProcess != null) {
            String name = activeProcess.getName();
            stopQuietly();
            ChatUtil.warn("Stopped " + name + ".");
        } else {
            inputOverride.clear();
            pathExecutor.clear(inputOverride);
        }
    }

    public void stopQuietly() {
        if (activeProcess != null) {
            activeProcess.onStop();
            activeProcess = null;
        }
        paused = false;
        pathExecutor.clear(inputOverride);
    }

    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            inputOverride.clear();
            return;
        }
        if (activeProcess == null || paused) {
            inputOverride.clear();
            return;
        }
        if (!activeProcess.isActive()) {
            stopQuietly();
            return;
        }
        activeProcess.onTick(mc);
        if (activeProcess != null && activeProcess.isActive() && !paused) {
            pathExecutor.tick(mc, inputOverride, config.maxFallHeight);
        } else {
            inputOverride.clear();
        }
    }
}
