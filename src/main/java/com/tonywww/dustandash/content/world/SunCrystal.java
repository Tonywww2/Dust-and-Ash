package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Ends the rain, once; the next rain comes after as long a time as the game itself would choose. */
public class SunCrystal extends PlatformItem {
    private static final int COOLDOWN = 200;
    private static final int SHORTEST_DRY_TIME = 12000;
    private static final int DRY_TIME_SPREAD = 168000;

    public SunCrystal(Properties properties) {
        super(properties);
    }

    @Override
    public void onUse(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel) {
            PlatformLevels.setRain(serverLevel, false);
            PlatformLevels.setRainTime(serverLevel, level.getRandom().nextInt(DRY_TIME_SPREAD) + SHORTEST_DRY_TIME);
            PlatformPlayers.startCooldown(player, this, COOLDOWN);
            player.getItemInHand(hand).shrink(1);
        }
    }
}
