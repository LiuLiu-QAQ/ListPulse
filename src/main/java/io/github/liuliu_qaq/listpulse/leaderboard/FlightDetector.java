package io.github.liuliu_qaq.listpulse.leaderboard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Optional;

public final class FlightDetector {
    private static final String[] FLIGHT_ITEM_MARKERS = {
            "jetpack",
            "jet_pack",
            "hoverpack",
            "paraglider",
            "glider",
            "glide",
            "elytra",
            "flight_tiara",
            "flugel_eye",
            "valkyrie_cape",
            "mekasuit_bodyarmor",
            "mekasuit",
            "draconic_chestpiece",
            "wyvern_chestpiece",
            "chaotic_chestpiece",
            "gravichestplate",
            "angel_ring",
            "ring_of_flight",
            "wings",
            "broom",
            "magic_carpet"
    };

    private static volatile boolean curiosChecked;
    private static volatile Method curiosGetInventoryMethod;
    private static volatile Method curiosGetEquippedMethod;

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
        return hasCuriosFlightItem(player);
    }

    private static boolean hasCuriosFlightItem(ServerPlayer player) {
        initCuriosReflection();
        Method getInventory = curiosGetInventoryMethod;
        Method getEquipped = curiosGetEquippedMethod;
        if (getInventory == null || getEquipped == null) {
            return false;
        }
        try {
            Object lazyObj = getInventory.invoke(null, player);
            if (!(lazyObj instanceof LazyOptional<?> lazy)) {
                return false;
            }
            Optional<?> resolved = lazy.resolve();
            if (resolved.isEmpty()) {
                return false;
            }
            Object handlerObj = getEquipped.invoke(resolved.get());
            if (!(handlerObj instanceof IItemHandler curios)) {
                return false;
            }
            int slots = curios.getSlots();
            for (int i = 0; i < slots; i++) {
                if (isFlightItem(curios.getStackInSlot(i))) {
                    return true;
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // Curios API mismatch or unavailable.
        }
        return false;
    }

    private static void initCuriosReflection() {
        if (curiosChecked) {
            return;
        }
        synchronized (FlightDetector.class) {
            if (curiosChecked) {
                return;
            }
            try {
                Class<?> curiosApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                Class<?> curiosHandler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                curiosGetInventoryMethod = curiosApi.getMethod("getCuriosInventory", LivingEntity.class);
                curiosGetEquippedMethod = curiosHandler.getMethod("getEquippedCurios");
            } catch (ReflectiveOperationException ignored) {
                curiosGetInventoryMethod = null;
                curiosGetEquippedMethod = null;
            } finally {
                curiosChecked = true;
            }
        }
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
