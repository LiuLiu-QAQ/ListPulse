package io.github.liuliu_qaq.listpulse.client;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ListPulseConfigScreen extends Screen {
    private final Screen parent;
    private EditBox commandBox;
    private Button pingTextButton;
    private Button pingBarsButton;

    public ListPulseConfigScreen(Screen parent) {
        super(Component.literal("ListPulse 个人面板"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = this.width / 2;

        this.commandBox = new EditBox(
                this.font,
                center - 150,
                44,
                240,
                20,
                Component.literal("命令")
        );
        this.commandBox.setValue("/listpulse status");
        this.addRenderableWidget(this.commandBox);
        this.addRenderableWidget(Button.builder(
                Component.literal("发送"),
                button -> sendCommand(this.commandBox.getValue())
        ).bounds(center + 95, 44, 55, 20).build());

        addCommandButton(center - 140, 82, "状态", "/listpulse status");
        addCommandButton(center - 45, 82, "管理员菜单", "/listpulse admin:menu");
        addCommandButton(center + 50, 82, "重载配置", "/listpulse reload");

        addCommandButton(center - 140, 108, "计分板开", "/listpulse board on");
        addCommandButton(center - 45, 108, "计分板关", "/listpulse board off");
        this.addRenderableWidget(Button.builder(
                Component.literal("关闭"),
                button -> this.onClose()
        ).bounds(center + 50, 108, 90, 20).build());

        addCommandButton(center - 140, 134, "页脚开", "/listpulse footer on");
        addCommandButton(center - 45, 134, "页脚关", "/listpulse footer off");
        this.addRenderableWidget(Button.builder(
                Component.literal("榜单设置"),
                button -> this.minecraft.setScreen(new LeaderboardSettingsScreen(this))
        ).bounds(center + 50, 134, 90, 20).build());

        addCommandButton(center - 140, 160, "主动探测开", "/listpulse ping on");
        addCommandButton(center - 45, 160, "主动探测关", "/listpulse ping off");

        this.pingTextButton = Button.builder(
                Component.empty(),
                button -> togglePingText()
        ).bounds(center - 140, 186, 90, 20).build();
        this.addRenderableWidget(this.pingTextButton);

        this.pingBarsButton = Button.builder(
                Component.empty(),
                button -> togglePingBars()
        ).bounds(center - 45, 186, 90, 20).build();
        this.addRenderableWidget(this.pingBarsButton);
        refreshToggleLabels();
    }

    private void addCommandButton(int x, int y, String label, String command) {
        this.addRenderableWidget(Button.builder(
                Component.literal(label),
                button -> sendCommand(command)
        ).bounds(x, y, 90, 20).build());
    }

    private void sendCommand(String command) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        String normalized = command.startsWith("/") ? command.substring(1) : command;
        if (!normalized.isBlank()) {
            this.minecraft.player.connection.sendCommand(normalized);
        }
    }

    private void togglePingText() {
        ListPulseClientConfig.setPingTextEnabled(!ListPulseClientConfig.pingTextEnabled);
        refreshToggleLabels();
    }

    private void togglePingBars() {
        ListPulseClientConfig.setShowPingBars(!ListPulseClientConfig.showPingBars);
        refreshToggleLabels();
    }

    private void refreshToggleLabels() {
        if (this.pingTextButton != null) {
            this.pingTextButton.setMessage(Component.literal(
                    "Ping文字: " + (ListPulseClientConfig.pingTextEnabled ? "开" : "关")
            ));
        }
        if (this.pingBarsButton != null) {
            this.pingBarsButton.setMessage(Component.literal(
                    "Ping信号格: " + (ListPulseClientConfig.showPingBars ? "开" : "关")
            ));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFF);
        graphics.drawString(
                this.font,
                "页脚/计分板/主动探测为个人设置；Ping文字/信号格仅本地客户端配置",
                20,
                this.height - 30,
                0xA0A0A0
        );
        graphics.drawString(
                this.font,
                "本地: pingText=" + ListPulseClientConfig.pingTextEnabled
                        + " | bars=" + ListPulseClientConfig.showPingBars
                        + " | format=" + ListPulseClientConfig.pingTextFormat
                        + " | common.enabled=" + ListPulseConfig.enabled
                        + " | activePing=" + ListPulseConfig.activePing,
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
