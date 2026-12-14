package com.itz0cat.schempilot;

import com.itz0cat.schempilot.command.CommandHandler;
import com.itz0cat.schempilot.config.PilotConfig;
import com.itz0cat.schempilot.hud.PilotHud;
import com.itz0cat.schempilot.pathing.InputOverride;
import com.itz0cat.schempilot.process.ProcessManager;
import com.itz0cat.schempilot.schematic.SchematicManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SchemPilotClient implements ClientModInitializer {
    public static final String MOD_ID = "schempilot";
    public static final String MOD_NAME = "SchemPilot";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    public static final KeyBinding.Category KEY_CATEGORY = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

    private static SchemPilotClient instance;

    private PilotConfig config;
    private InputOverride inputOverride;
    private ProcessManager processManager;
    private SchematicManager schematicManager;
    private CommandHandler commandHandler;

    private KeyBinding buildKey;
    private KeyBinding pauseKey;
    private KeyBinding stopKey;

    public static SchemPilotClient getInstance() {
        return instance;
    }

    public PilotConfig getConfig() {
        return config;
    }

    public InputOverride getInputOverride() {
        return inputOverride;
    }

    public ProcessManager getProcessManager() {
        return processManager;
    }

    public SchematicManager getSchematicManager() {
        return schematicManager;
    }

    public CommandHandler getCommandHandler() {
        return commandHandler;
    }

    @Override
    public void onInitializeClient() {
        instance = this;
        this.config = PilotConfig.load(FabricLoader.getInstance().getConfigDir());
        this.inputOverride = new InputOverride();
        this.processManager = new ProcessManager(config, inputOverride);
        this.schematicManager = new SchematicManager(FabricLoader.getInstance().getGameDir());
        this.commandHandler = new CommandHandler(this);

        buildKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.schempilot.build", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, KEY_CATEGORY
        ));
        pauseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.schempilot.pause", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, KEY_CATEGORY
        ));
        stopKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.schempilot.stop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, KEY_CATEGORY
        ));

        commandHandler.registerBrigadier();
        ClientSendMessageEvents.ALLOW_CHAT.register(msg -> commandHandler.handleChatMessage(msg));

        HudElementRegistry.attachElementAfter(
            VanillaHudElements.CHAT,
            Identifier.of(MOD_ID, "hud"),
            PilotHud::render
        );

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (buildKey.wasPressed()) {
                commandHandler.startBuildFlow();
            }
            while (pauseKey.wasPressed()) {
                processManager.setPaused(!processManager.isPaused());
            }
            while (stopKey.wasPressed()) {
                processManager.stop();
            }
            processManager.tick(mc);
        });

        LOGGER.info("SchemPilot initialized (MC 1.21.11). Auto-build on schematic load is disabled.");
    }
}
