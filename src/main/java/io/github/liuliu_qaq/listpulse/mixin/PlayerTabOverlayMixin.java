package io.github.liuliu_qaq.listpulse.mixin;

import io.github.liuliu_qaq.listpulse.client.ListPulseClientConfig;
import io.github.liuliu_qaq.listpulse.client.ListPulsePingRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Unique
    @Final
    private static final int PING_TEXT_EXTRA_WIDTH = 45;

    @ModifyConstant(method = "render", constant = @Constant(intValue = 13))
    private int listpulse$expandPlayerSlot(int original) {
        return ListPulseClientConfig.pingTextEnabled
                ? original + PING_TEXT_EXTRA_WIDTH
                : original;
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;"
                            + "renderPingIcon(Lnet/minecraft/client/gui/GuiGraphics;IIILnet/minecraft/client/multiplayer/PlayerInfo;)V"
            )
    )
    private void listpulse$renderPing(
            PlayerTabOverlay overlay,
            GuiGraphics graphics,
            int width,
            int x,
            int y,
            PlayerInfo player
    ) {
        ListPulsePingRenderer.render(Minecraft.getInstance(), overlay, graphics, width, x, y, player);
    }
}
