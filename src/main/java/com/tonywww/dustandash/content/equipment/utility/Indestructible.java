package com.tonywww.dustandash.content.equipment.utility;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.equipment.EquipmentSounds;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Strong protection for a few seconds; blocks {@link RockSolid} as well. */
public class Indestructible extends PlatformItem {
    public Indestructible(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            PlatformPlayers.startCooldown(player, this, EquipmentConfig.UTILITIES.indestructibleCooldown.get());
            PlatformPlayers.startCooldown(player, EquipmentItems.ROCK_SOLID.get(), EquipmentConfig.UTILITIES.rockSolidCooldown.get());
            player.addEffect(StatusEffect.ABSORPTION.of(120, 5));
            player.addEffect(StatusEffect.RESISTANCE.of(160, 3));
            player.addEffect(StatusEffect.SLOWNESS.of(60, 0));
            level.playSound(null, player.blockPosition(), EquipmentSounds.INDESTRUCTIBLE.get(), SoundSource.PLAYERS, 1F, 1F);
        }
    }
}
