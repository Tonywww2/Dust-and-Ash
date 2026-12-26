package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.content.equipment.client.EquipmentClient;
import com.tonywww.dustandash.content.equipment.curio.CurioCombat;
import com.tonywww.dustandash.content.equipment.curio.CurioCooldownManager;
import com.tonywww.dustandash.content.equipment.curio.CurioCooldownSyncPacket;
import com.tonywww.dustandash.content.equipment.curio.OutsideEntity;
import com.tonywww.dustandash.content.equipment.curio.OutsidePacket;
import com.tonywww.dustandash.content.equipment.curio.OutsideRift;
import com.tonywww.dustandash.content.equipment.curio.TemporaryGameModeController;
import com.tonywww.dustandash.content.equipment.curio.VoidRingRescue;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.entity.PlatformEntityEvents;
import com.tonywww.dustandash.platform.level.PlatformLevelEvents;
import com.tonywww.dustandash.platform.player.PlatformPlayerEvents;
import net.minecraft.server.level.ServerPlayer;

/** Tools, armor, weapons, curios and utilities. */
public final class Equipment {
    private Equipment() {
    }

    public static void bootstrap() {
        EquipmentItems.bootstrap();
        EquipmentConfig.bootstrap();
        EquipmentEntities.bootstrap();
        EquipmentParticles.bootstrap();
        EquipmentSounds.bootstrap();
        CurioCooldownSyncPacket.bootstrap();
        ImbaModeSyncPacket.bootstrap();
        OutsidePacket.bootstrap();
        PlatformEntityEvents.onAttack(CurioCombat::onAttack);
        PlatformEntityEvents.onDamage(CurioCombat::onDamage);
        // After the halos, which change the damage.
        PlatformEntityEvents.onDamage(OutsideRift::onDamage);
        PlatformLevelEvents.onTickEnd(OutsideEntity::settle);
        PlatformEntityEvents.onDeath(VoidRingRescue::rescue);
        keepPlayerState();
        if (Platform.isPhysicalClient()) {
            EquipmentClient.bootstrap();
        }
    }

    /** Cooldowns and spectator time survive death, and the client always knows what applies. */
    private static void keepPlayerState() {
        PlatformPlayerEvents.onTickEnd(TemporaryGameModeController::reconcile);
        PlatformPlayerEvents.onLogin(Equipment::reconcileAndSync);
        PlatformPlayerEvents.onLogout(TemporaryGameModeController::reconcile);
        PlatformPlayerEvents.onDimensionChanged(Equipment::reconcileAndSync);
        PlatformPlayerEvents.onRespawn(Equipment::reconcileAndSync);
        PlatformPlayerEvents.onCopied((original, clone) -> {
            TemporaryGameModeController.copyState(original, clone);
            CurioCooldownManager.copyState(original, clone);
        });
        PlatformPlayerEvents.onGameModeChange(TemporaryGameModeController::allowsGameMode);
        PlatformConfig.onCommonReload(server -> server.getPlayerList().getPlayers().forEach(ImbaModeSyncPacket::send));
    }

    private static void reconcileAndSync(ServerPlayer player) {
        TemporaryGameModeController.reconcile(player);
        CurioCooldownManager.sync(player);
        ImbaModeSyncPacket.send(player);
    }
}
