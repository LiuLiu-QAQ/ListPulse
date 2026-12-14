package io.github.liuliu_qaq.listpulse.client;

import io.github.liuliu_qaq.listpulse.mixin.PlayerTabOverlayInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.IllegalFormatException;
import java.util.Locale;

public final class ListPulsePingRenderer {
    private static final int PING_TEXT_RENDER_OFFSET = -13;
    private static final int GREEN = 0x55FF55;
    private static final int YELLOW = 0xFFFF55;
    private static final int RED = 0xFF5555;

    private ListPulsePingRenderer() {
    }

    public static void render(
            Minecraft minecraft,
            PlayerTabOverlay overlay,
            GuiGraphics graphics,
            int width,
            int x,
            int y,
            PlayerInfo player
    ) {
        boolean renderText = ListPulseClientConfig.pingTextEnabled;
        boolean renderBars = ListPulseClientConfig.showPingBars;

        if (renderText) {
            int latency = player.getLatency();
            String text = formatLatency(latency);
            int textWidth = minecraft.font.width(text);
            int textX = width + x - textWidth;
            int color = ListPulseClientConfig.pingTextAutoColor
                    ? pingColor(latency)
                    : ListPulseClientConfig.pingTextColor;
            if (renderBars) {
                textX += PING_TEXT_RENDER_OFFSET;
            }

            graphics.drawString(minecraft.font, text, textX, y, color, false);
        }

        if (renderBars) {
            ((PlayerTabOverlayInvoker) overlay).listpulse$invokeRenderPingIcon(
                    graphics,
                    width,
                    x,
                    y,
                    player
            );
        }
    }

    private static String formatLatency(int latency) {
        try {
            return String.format(Locale.ROOT, ListPulseClientConfig.pingTextFormat, latency);
        } catch (IllegalFormatException exception) {
            return latency + "ms";
        }
    }

    private static int pingColor(int latency) {
        if (latency < 0) {
            return ListPulseClientConfig.pingTextColor;
        }
        if (latency <= 50) {
            return GREEN;
        }
        if (latency <= 150) {
            return YELLOW;
        }
        return RED;
    }
}
