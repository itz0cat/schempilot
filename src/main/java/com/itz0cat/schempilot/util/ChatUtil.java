package com.itz0cat.schempilot.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ChatUtil {
    private static final String PREFIX = "§8[§bSchemPilot§8] §r";

    private ChatUtil() {
    }

    public static void info(String msg) {
        send(Text.literal(PREFIX + "§7" + msg));
    }

    public static void success(String msg) {
        send(Text.literal(PREFIX + "§a" + msg));
    }

    public static void warn(String msg) {
        send(Text.literal(PREFIX + "§e" + msg));
    }

    public static void error(String msg) {
        send(Text.literal(PREFIX + "§c" + msg));
    }

    public static void raw(Text text) {
        send(text);
    }

    public static void clickableCommand(String label, String command, String hoverText, Formatting color) {
        MutableText btn = Text.literal(label)
            .setStyle(Style.EMPTY
                .withColor(color)
                .withBold(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Text.literal(hoverText))));
        send(Text.literal(PREFIX).append(btn));
    }

    public static void clickableSchematicChoice(int index, String name, String info, String command) {
        MutableText line = Text.literal(PREFIX + "§f" + index + ". §b" + name + " §7(" + info + ") ");
        MutableText btn = Text.literal("[Load Single]")
            .setStyle(Style.EMPTY
                .withColor(Formatting.GREEN)
                .withBold(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Text.literal("Click to select only " + name))));
        send(line.append(btn));
    }

    private static void send(Text text) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null) {
            mc.execute(() -> {
                if (mc.inGameHud != null) {
                    mc.inGameHud.getChatHud().addMessage(text);
                }
            });
        }
    }
}
