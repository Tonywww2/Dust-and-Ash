package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Makes it rain, once. */
public class RainCrystal extends PlatformItem {
    private static final int COOLDOWN = 200;

    public RainCrystal(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            PlatformPlayers.startCooldown(player, this, COOLDOWN);
            PlatformLevels.setRain(serverLevel, true);
            player.getItemInHand(hand).shrink(1);
        }
    }
}
