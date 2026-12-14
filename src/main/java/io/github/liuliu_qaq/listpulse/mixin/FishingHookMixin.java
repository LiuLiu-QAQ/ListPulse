package io.github.liuliu_qaq.listpulse.mixin;

import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @Shadow
    public abstract Entity getHookedIn();

    @Shadow
    public abstract Player getPlayerOwner();

    @Inject(method = "retrieve", at = @At("HEAD"))
    private void listpulse$onRetrieve(ItemStack stack, CallbackInfoReturnable<Integer> callback) {
        if (this.getHookedIn() != null && this.getPlayerOwner() instanceof ServerPlayer player) {
            LeaderboardTracker.addFish(player);
        }
    }
}
