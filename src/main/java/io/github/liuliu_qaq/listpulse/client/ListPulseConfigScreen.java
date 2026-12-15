package io.github.liuliu_qaq.listpulse.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ListPulseConfigScreen extends Screen {
    private final Screen parent;
    private EditBox commandBox;
    private EditBox pingFormatBox;
    private EditBox pingColorBox;
    private Button pingTextButton;
    private Button pingBarsButton;
    private Button pingAutoColorButton;
    private Component statusFeedback = Component.empty();
    private int statusFeedbackColor = 0x55FF55;

    public ListPulseConfigScreen(Screen parent) {
        super(Component.translatable("gui.listpulse.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = this.width / 2;

        this.commandBox = new EditBox(
                this.font,
                center - 150,
                34,
                240,
                20,
                Component.translatable("gui.listpulse.command")
        );
        this.commandBox.setValue("/listpulse status");
        this.addRenderableWidget(this.commandBox);
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.listpulse.send"),
                button -> sendCommand(this.commandBox.getValue())
        ).bounds(center + 95, 34, 55, 20).build());

        addCommandButton(center - 150, 62, "gui.listpulse.status", "/listpulse status", 72);
        addCommandButton(center - 74, 62, "gui.listpulse.my_stats", "/listpulse stats", 72);
        addCommandButton(center + 2, 62, "gui.listpulse.admin_menu", "/listpulse admin:menu", 72);
        addCommandButton(center + 78, 62, "gui.listpulse.reload", "/listpulse reload", 72);

        addCommandButton(center - 150, 88, "gui.listpulse.board_on", "/listpulse board on", 96);
        addCommandButton(center - 48, 88, "gui.listpulse.board_off", "/listpulse board off", 96);
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.listpulse.leaderboard_settings"),
                button -> {
                    if (this.minecraft != null) {
                        this.minecraft.setScreen(new LeaderboardSettingsScreen(this));
                    }
                }
        ).bounds(center + 54, 88, 96, 20).build());

        addCommandButton(center - 150, 114, "gui.listpulse.footer_on", "/listpulse footer on", 96);
        addCommandButton(center - 48, 114, "gui.listpulse.footer_off", "/listpulse footer off", 96);
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.listpulse.close"),
                button -> this.onClose()
        ).bounds(center + 54, 114, 96, 20).build());

        addCommandButton(center - 150, 140, "gui.listpulse.ping_on", "/listpulse ping on", 96);
        addCommandButton(center - 48, 140, "gui.listpulse.ping_off", "/listpulse ping off", 96);

        this.pingTextButton = Button.builder(
                Component.empty(),
                button -> togglePingText()
        ).bounds(center - 150, 168, 96, 20).build();
        this.addRenderableWidget(this.pingTextButton);

        this.pingBarsButton = Button.builder(
                Component.empty(),
                button -> togglePingBars()
        ).bounds(center - 48, 168, 96, 20).build();
        this.addRenderableWidget(this.pingBarsButton);

        this.pingAutoColorButton = Button.builder(
                Component.empty(),
                button -> togglePingAutoColor()
        ).bounds(center + 54, 168, 96, 20).build();
        this.addRenderableWidget(this.pingAutoColorButton);

        this.pingFormatBox = new EditBox(
                this.font,
                center - 150,
                204,
                96,
                18,
                Component.translatable("gui.listpulse.ping_format_label")
        );
        this.pingFormatBox.setValue(ListPulseClientConfig.pingTextFormat);
        this.addRenderableWidget(this.pingFormatBox);

        this.pingColorBox = new EditBox(
                this.font,
                center - 48,
                204,
                96,
                18,
                Component.translatable("gui.listpulse.ping_color_label")
        );
        this.pingColorBox.setValue(ListPulseClientConfig.pingTextColorHex);
        this.addRenderableWidget(this.pingColorBox);

        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.listpulse.save_client"),
                button -> saveClientFields()
        ).bounds(center + 54, 203, 96, 20).build());

        refreshToggleLabels();
    }

    private void addCommandButton(int x, int y, String langKey, String command, int width) {
        this.addRenderableWidget(Button.builder(
                Component.translatable(langKey),
                button -> sendCommand(command)
        ).bounds(x, y, width, 20).build());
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

    private void togglePingAutoColor() {
        ListPulseClientConfig.setPingTextAutoColor(!ListPulseClientConfig.pingTextAutoColor);
        refreshToggleLabels();
    }

    private void saveClientFields() {
        if (!ListPulseClientConfig.setPingTextFormat(this.pingFormatBox.getValue())) {
            this.statusFeedback = Component.translatable("gui.listpulse.invalid_format");
            this.statusFeedbackColor = 0xFF5555;
            return;
        }
        if (!ListPulseClientConfig.setPingTextColor(this.pingColorBox.getValue())) {
            this.statusFeedback = Component.translatable("gui.listpulse.invalid_color");
            this.statusFeedbackColor = 0xFF5555;
            return;
        }
        this.pingColorBox.setValue(ListPulseClientConfig.pingTextColorHex);
        this.statusFeedback = Component.translatable("gui.listpulse.saved_client");
        this.statusFeedbackColor = 0x55FF55;
    }

    private void refreshToggleLabels() {
        Component on = Component.translatable("gui.listpulse.on");
        Component off = Component.translatable("gui.listpulse.off");
        if (this.pingTextButton != null) {
            this.pingTextButton.setMessage(Component.translatable(
                    "gui.listpulse.ping_text",
                    ListPulseClientConfig.pingTextEnabled ? on : off
            ));
        }
        if (this.pingBarsButton != null) {
            this.pingBarsButton.setMessage(Component.translatable(
                    "gui.listpulse.ping_bars",
                    ListPulseClientConfig.showPingBars ? on : off
            ));
        }
        if (this.pingAutoColorButton != null) {
            this.pingAutoColorButton.setMessage(Component.translatable(
                    "gui.listpulse.ping_auto_color",
                    ListPulseClientConfig.pingTextAutoColor ? on : off
            ));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        int center = this.width / 2;
        graphics.drawCenteredString(this.font, this.title, center, 12, 0xFFFFFF);
        graphics.drawString(
                this.font,
                Component.translatable("gui.listpulse.ping_format_label"),
                center - 150,
                193,
                0xA0A0A0
        );
        graphics.drawString(
                this.font,
                Component.translatable("gui.listpulse.ping_color_label"),
                center - 48,
                193,
                0xA0A0A0
        );
        if (!this.statusFeedback.getString().isEmpty()) {
            graphics.drawCenteredString(this.font, this.statusFeedback, center, 228, this.statusFeedbackColor);
        }
        graphics.drawCenteredString(
                this.font,
                Component.translatable("gui.listpulse.footer_hint"),
                center,
                this.height - 18,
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
