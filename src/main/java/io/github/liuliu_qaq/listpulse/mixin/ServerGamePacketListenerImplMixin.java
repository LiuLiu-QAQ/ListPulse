package io.github.liuliu_qaq.listpulse.mixin;

import io.github.liuliu_qaq.listpulse.ping.PingService;
import net.minecraft.network.protocol.game.ServerboundPongPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer f_9743_;

    @Inject(method = "handlePong", at = @At("HEAD"))
    private void listpulse$handlePong(ServerboundPongPacket packet, CallbackInfo ci) {
        PingService.onPong(this.f_9743_, packet.getId());
    }
}
