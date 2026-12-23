package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** The Void Ring saves its wearer from death and makes a spectator of the player for a while. */
public final class VoidRingRescue {
    private VoidRingRescue() {
    }

    /** {@code true} if the entity stays alive. */
    public static boolean rescue(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)
                || !isVoidRingEquipped(player)
                || CurioCooldownManager.isOnCooldown(player, CurioCooldownManager.VOID_RING)) {
            return false;
        }
        float restoredHealth = player.getMaxHealth() * EquipmentConfig.CURIOS.voidRingHealthRestoreMultiplier.get().floatValue();
        player.setHealth(Math.max(1F, Math.min(player.getMaxHealth(), restoredHealth)));
        player.removeAllEffects();
        player.getFoodData().setFoodLevel(EquipmentConfig.CURIOS.voidRingFoodLevel.get());
        player.getFoodData().setSaturation(EquipmentConfig.CURIOS.voidRingSaturationLevel.get().floatValue());

        int cooldown = EquipmentConfig.CURIOS.voidRingCooldownTicks.get();
        CurioCooldownManager.start(player, CurioCooldownManager.VOID_RING, cooldown);
        PlatformPlayers.startCooldown(player, EquipmentItems.VOID_RING.get(), cooldown);
        TemporaryGameModeController.enterSpectator(player, EquipmentConfig.CURIOS.voidRingSpectatorDurationTicks.get(),
            ImbaRules.voidRingGrantsResistance());
        return true;
    }

    private static boolean isVoidRingEquipped(ServerPlayer player) {
        return PlatformCurio.isWearing(player, EquipmentItems.VOID_RING.get());
    }

    /** With the ring the forged halos work at any brightness, unless the config says otherwise. */
    static boolean bypassesHaloBrightness(ServerPlayer player) {
        return EquipmentConfig.CURIOS.voidRingBypassesHaloBrightness.get() && isVoidRingEquipped(player);
    }
}
