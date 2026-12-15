package io.github.liuliu_qaq.listpulse.welcome;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.i18n.ListPulseMessages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WelcomeService {
    private static final Pattern FORMATTING_CODE = Pattern.compile("\u00a7.");
    private static final Pattern PLACEHOLDER = Pattern.compile("%server_name%|%listpulse_link%|%menu_command%");

    private WelcomeService() {
    }

    public static void send(ServerPlayer player) {
        if (ListPulseConfig.welcomeMessage == null || ListPulseConfig.welcomeMessage.isBlank()) {
            return;
        }

        String version = modVersion();
        MutableComponent message = buildMessage(player.server, version);
        if (!message.getString().isEmpty()) {
            player.sendSystemMessage(message);
        }
    }

    private static MutableComponent buildMessage(MinecraftServer server, String version) {
        String template = ListPulseConfig.welcomeMessage.replace("\\n", "\n");
        Matcher matcher = PLACEHOLDER.matcher(template);
        MutableComponent message = Component.empty();
        int last = 0;

        while (matcher.find()) {
            if (matcher.start() > last) {
                message.append(Component.literal(template.substring(last, matcher.start()))
                        .withStyle(ChatFormatting.GOLD));
            }
            switch (matcher.group()) {
                case "%server_name%" -> message.append(serverName(server));
                case "%listpulse_link%" -> message.append(listPulseLink(version));
                case "%menu_command%" -> message.append(commandLink());
                default -> message.append(Component.literal(matcher.group()));
            }
            last = matcher.end();
        }

        if (last < template.length()) {
            message.append(Component.literal(template.substring(last)).withStyle(ChatFormatting.GOLD));
        }
        return message;
    }

    private static Component serverName(MinecraftServer server) {
        String motd = server.getMotd();
        String firstLine = firstLine(motd);
        String plainFirstLine = FORMATTING_CODE.matcher(firstLine).replaceAll("").trim();
        if (plainFirstLine.isBlank() || plainFirstLine.equalsIgnoreCase("A Minecraft Server")) {
            String levelName = server.getWorldData().getLevelName();
            if (levelName != null && !levelName.isBlank()) {
                firstLine = levelName;
            }
        }
        return Component.literal(firstLine + "\u00a7r");
    }

    private static String firstLine(String motd) {
        if (motd == null || motd.isBlank()) {
            return "";
        }
        return motd.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .findFirst()
                .orElse("");
    }

    private static String modVersion() {
        return ModList.get()
                .getModContainerById(ListPulseMod.MODID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    private static Component commandLink() {
        Style style = Style.EMPTY
                .withColor(ChatFormatting.GREEN)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/listpulse"))
                .withHoverEvent(new HoverEvent(
                        HoverEvent.Action.SHOW_TEXT,
                        Component.literal(ListPulseMessages.get("welcome.cmd_hover"))
                ));
        return Component.literal("/listpulse").withStyle(style);
    }

    private static Component listPulseLink(String version) {
        Style style = Style.EMPTY
                .withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, ListPulseConfig.welcomeLinkUrl))
                .withHoverEvent(new HoverEvent(
                        HoverEvent.Action.SHOW_TEXT,
                        Component.literal(ListPulseMessages.get("welcome.link_hover"))
                ));
        return Component.literal("ListPulse " + version).withStyle(style);
    }
}
