package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.EquipmentEntities;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.EquipmentParticles;
import com.tonywww.dustandash.content.equipment.ImbaModeSyncPacket;
import com.tonywww.dustandash.content.equipment.curio.CurioCooldownSyncPacket;
import com.tonywww.dustandash.content.equipment.curio.OutsideEntity;
import com.tonywww.dustandash.content.equipment.curio.OutsidePacket;
import com.tonywww.dustandash.platform.client.PlatformClient;
import com.tonywww.dustandash.platform.client.SmokeStyle;
import com.tonywww.dustandash.platform.equipment.client.CurioRendering;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** The client half of the module: looks of entities and curios, overlays, tooltips and what the server sends. */
public final class EquipmentClient {
    private static final SmokeStyle DARK_SMOKE = new SmokeStyle(0.025F, 0.02F, 0.035F, 0.82F, 0.12F, 0.08F, 16, 9, 0.92F, -0.002F);
    private static final float STAFF_SCALE = 1.5F;
    private static final double HALO_BELOW = 0.16D;
    private static final double HALO_BEHIND = 0.24D;
    private static final float HALO_SCALE = 2F;
    private static final double RIFT_BELOW = -0.25D;
    private static final double RIFT_BEHIND = 0.42D;

    private EquipmentClient() {
    }

    public static void bootstrap() {
        CurioCooldownSyncPacket.MESSAGE.handleOnClient(message -> ClientCurioCooldowns.replace(message.cooldowns()));
        ImbaModeSyncPacket.MESSAGE.handleOnClient(message -> ClientImbaMode.update(message.enabled()));
        OutsidePacket.MESSAGE.handleOnClient(message -> {
            Level level = Minecraft.getInstance().level;
            if (level != null && level.getEntity(message.rift()) instanceof OutsideEntity outside) {
                OutsideField.follow(outside, message);
            }
        });
        PlatformClient.onLogout(() -> {
            ClientImbaMode.clear();
            ClientCurioCooldowns.clear();
            OutsideField.clear();
        });
        PlatformClient.thrownItem(EquipmentEntities.LIGHTNING_BULLET);
        PlatformClient.shape(EquipmentEntities.LIGHT_STAFF, new LightStaffShape(), STAFF_SCALE);
        PlatformClient.shape(EquipmentEntities.LIGHTNING_ARC, LightningArcShape::of);
        PlatformClient.shapes(EquipmentEntities.OUTSIDE, OutsideShape::of);
        PlatformClient.smoke(EquipmentParticles.DARK_SMOKE, DARK_SMOKE);
        PlatformClient.overlayBelowAll("white_lightning", WhiteLightningOverlay::draw);
        PlatformClient.overlayAboveAll("curio_cooldowns", CurioCooldownOverlay::draw);
        PlatformClient.onSetup(() -> {
            CurioRendering.showOnBack(EquipmentItems.LIGHT_FORGED_HALO.get(), new ForgedHaloShape(true), HALO_BELOW, HALO_BEHIND, HALO_SCALE);
            CurioRendering.showOnBack(EquipmentItems.DARK_FORGED_HALO.get(), new ForgedHaloShape(false), HALO_BELOW, HALO_BEHIND, HALO_SCALE);
            CurioRendering.showOnBack(EquipmentItems.OUTSIDE_RIFT.get(), new OutsideRiftShape(), RIFT_BELOW, RIFT_BEHIND, 1F);
            EquipmentTooltips.register();
        });
    }
}
