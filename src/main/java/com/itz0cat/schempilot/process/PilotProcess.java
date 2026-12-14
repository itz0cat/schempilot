package com.itz0cat.schempilot.process;

import net.minecraft.client.MinecraftClient;

public interface PilotProcess {
    String getName();

    String getStatusText();

    boolean isActive();

    void onTick(MinecraftClient mc);

    void onStop();
}
