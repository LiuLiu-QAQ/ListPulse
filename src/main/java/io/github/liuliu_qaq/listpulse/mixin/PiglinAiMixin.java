package io.github.liuliu_qaq.listpulse.mixin;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.leaderboard.LeaderboardTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
    @Unique
    private static final Map<UUID, UUID> LISTPULSE_BARTER_OWNERS = new ConcurrentHashMap<>();

    @Shadow
    protected static boolean isBarterCurrency(ItemStack stack) {
        throw new AssertionError();
    }

    @Inject(method = "mobInteract", at = @At("RETURN"))
    private static void listpulse$onMobInteract(
            Piglin piglin,
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!ListPulseConfig.includePiglinBarter || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (cir.getReturnValue().consumesAction()) {
            LISTPULSE_BARTER_OWNERS.put(piglin.getUUID(), serverPlayer.getUUID());
        }
    }

    @Inject(method = "pickUpItem", at = @At("HEAD"))
    private static void listpulse$onPickUpItem(Piglin piglin, ItemEntity itemEntity, CallbackInfo ci) {
        if (!ListPulseConfig.includePiglinBarter || itemEntity == null) {
            return;
        }
        if (!isBarterCurrency(itemEntity.getItem())) {
            return;
        }
        Entity owner = itemEntity.getOwner();
        if (owner instanceof ServerPlayer serverPlayer) {
            LISTPULSE_BARTER_OWNERS.put(piglin.getUUID(), serverPlayer.getUUID());
        }
    }

    @Inject(method = "throwItems", at = @At("HEAD"))
    private static void listpulse$onThrowItems(Piglin piglin, List<ItemStack> items, CallbackInfo ci) {
        if (!ListPulseConfig.includePiglinBarter || items == null || items.isEmpty() || piglin.getServer() == null) {
            return;
        }
        UUID ownerUuid = LISTPULSE_BARTER_OWNERS.remove(piglin.getUUID());
        ServerPlayer player = ownerUuid != null ? piglin.getServer().getPlayerList().getPlayer(ownerUuid) : null;
        if (player == null) {
            Player nearest = piglin.getBrain()
                    .getMemory(MemoryModuleType.NEAREST_VISIBLE_PLAYER)
                    .orElse(null);
            if (nearest instanceof ServerPlayer serverPlayer) {
                player = serverPlayer;
            }
        }
        if (player != null) {
            LeaderboardTracker.addPiglinBarter(player);
        }
    }
}
