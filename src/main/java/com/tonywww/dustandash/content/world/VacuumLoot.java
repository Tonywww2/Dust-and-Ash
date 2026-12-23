package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.data.PlatformLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What the vacuums find in dust: the loot tables {@code dustandash:gameplay/vacuum/…}. */
public final class VacuumLoot {
    public static final String HAND_VACUUM = "gameplay/vacuum/hand";
    public static final String IRON_VACUUM = "gameplay/vacuum/iron";

    private VacuumLoot() {
    }

    /** Drops one roll of {@code table} at the block; the player's luck counts. */
    static void drop(ServerLevel level, BlockPos pos, Player player, String table) {
        for (ItemStack stack : PlatformLoot.roll(level, table, player.getLuck())) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F, stack));
        }
    }
}
