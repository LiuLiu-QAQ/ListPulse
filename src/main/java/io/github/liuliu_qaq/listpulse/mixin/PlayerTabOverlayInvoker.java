package io.github.liuliu_qaq.listpulse.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PlayerTabOverlay.class)
public interface PlayerTabOverlayInvoker {
    @Invoker("renderPingIcon")
    void listpulse$invokeRenderPingIcon(GuiGraphics graphics, int width, int x, int y, PlayerInfo player);
}
