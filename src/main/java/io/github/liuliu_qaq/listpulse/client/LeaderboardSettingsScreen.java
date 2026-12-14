package io.github.liuliu_qaq.listpulse.client;

import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardType;
import io.github.liuliu_qaq.listpulse.leaderboard.ListPulseLeaderboardSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class LeaderboardSettingsScreen extends Screen {
    private final Screen parent;

    public LeaderboardSettingsScreen(Screen parent) {
        super(Component.literal("ListPulse 榜单设置"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int startY = 42;
        int index = 0;
        for (LeaderboardType type : LeaderboardType.values()) {
            int column = index % 3;
            int row = index / 3;
            int x = center - 225 + column * 150;
            int y = startY + row * 24;
            this.addRenderableWidget(Button.builder(
                    Component.literal(type.totalBoard()
                            ? ListPulseLeaderboardSettings.totalTitle()
                            : type.title()),
                    button -> sendCommand("/listpulse view " + type.id())
            ).bounds(x, y, 145, 20).build());
            index++;
        }

        int controlsY = startY + ((index + 2) / 3) * 24 + 12;
        this.addRenderableWidget(Button.builder(
                Component.literal("排名数字: 开"),
                button -> sendCommand("/listpulse ranks on")
        ).bounds(center - 150, controlsY, 100, 20).build());
        this.addRenderableWidget(Button.builder(
                Component.literal("排名数字: 关"),
                button -> sendCommand("/listpulse ranks off")
        ).bounds(center - 45, controlsY, 100, 20).build());
        this.addRenderableWidget(Button.builder(
                Component.literal("关闭"),
                button -> this.onClose()
        ).bounds(center + 60, controlsY, 90, 20).build());
    }

    private void sendCommand(String command) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        String normalized = command.startsWith("/") ? command.substring(1) : command;
        this.minecraft.player.connection.sendCommand(normalized);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
        graphics.drawString(
                this.font,
                "右侧计分板使用服务端原版样式；点击榜单切换，排名设置会持久化",
                20,
                this.height - 16,
                0xA0A0A0
        );
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

}
