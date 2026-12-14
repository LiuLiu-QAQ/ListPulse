package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public final class FlightDetector {
    private static final String[] FLIGHT_ITEM_MARKERS = {
            "jetpack",
            "jet_pack",
            "paraglider",
            "glider",
            "glide",
            "flight_tiara",
            "flugel_eye",
            "valkyrie_cape",
            "mekasuit_bodyarmor",
            "draconic_chestpiece",
            "wyvern_chestpiece",
            "chaotic_chestpiece",
            "angel_ring",
            "ring_of_flight"
    };

    private FlightDetector() {
    }

    public static boolean isFlying(ServerPlayer player) {
        if (player == null || player.isSpectator()) {
            return false;
        }
        if (player.getVehicle() != null) {
            return false;
        }
        if (player.isFallFlying()) {
            return true;
        }
        if (player.getPose() == Pose.FALL_FLYING) {
            return true;
        }
        if (player.getAbilities().flying) {
            return true;
        }
        if (!player.onGround() && player.getAbilities().mayfly) {
            return true;
        }
        if (!player.onGround() && player.isNoGravity()) {
            return true;
        }
        if (!player.onGround() && hasFlightEquipment(player)) {
            return true;
        }

        for (MobEffectInstance effect : player.getActiveEffects()) {
            String id = effect.getEffect().getDescriptionId().toLowerCase(Locale.ROOT);
            if (id.contains("flight")
                    || id.contains("fly")
                    || id.contains("glide")
                    || id.contains("levitation")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasFlightEquipment(ServerPlayer player) {
        if (isFlightItem(player.getMainHandItem()) || isFlightItem(player.getOffhandItem())) {
            return true;
        }
        for (ItemStack stack : player.getArmorSlots()) {
            if (isFlightItem(stack)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFlightItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        String descriptionId = stack.getItem().getDescriptionId().toLowerCase(Locale.ROOT);
        String className = stack.getItem().getClass().getName().toLowerCase(Locale.ROOT);
        for (String marker : FLIGHT_ITEM_MARKERS) {
            if (descriptionId.contains(marker) || className.contains(marker)) {
                return true;
            }
        }
        return false;
    }
}
