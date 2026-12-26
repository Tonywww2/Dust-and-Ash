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

/** Some protection for a few seconds; blocks {@link Indestructible} as well. */
public class RockSolid extends PlatformItem {
    public RockSolid(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            PlatformPlayers.startCooldown(player, this, EquipmentConfig.UTILITIES.rockSolidCooldown.get());
            PlatformPlayers.startCooldown(player, EquipmentItems.INDESTRUCTIBLE.get(), EquipmentConfig.UTILITIES.indestructibleCooldown.get());
            player.addEffect(StatusEffect.ABSORPTION.of(100, 3));
            player.addEffect(StatusEffect.RESISTANCE.of(120, 0));
            player.addEffect(StatusEffect.SLOWNESS.of(80, 1));
            level.playSound(null, player.blockPosition(), EquipmentSounds.ROCK_SOLID.get(), SoundSource.PLAYERS, 1F, 1F);
        }
    }
}
