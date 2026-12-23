package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.level.PlatformSounds;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

import java.util.Objects;

/** Sucks up a block of dust, if it succeeds. */
public class HandVacuum extends PlatformItem {
    private static final int SUCCESS_COOLDOWN = 15;
    private static final int FAILURE_COOLDOWN = 10;

    public HandVacuum(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            Player player = Objects.requireNonNull(context.getPlayer());
            if (suckUp(level, context.getClickedPos(), player)) {
                PlatformItems.damageItem(stack, 1, player, player.getUsedItemHand());
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    private boolean suckUp(ServerLevel level, BlockPos pos, Player player) {
        if (!level.getBlockState(pos).is(WorldBlocks.DUST.get()) || PlatformPlayers.isOnCooldown(player, this)) {
            return false;
        }
        if (level.getRandom().nextDouble() >= WorldConfig.VACUUMS.handVacuumSuccessRate.get()) {
            PlatformPlayers.startCooldown(player, this, FAILURE_COOLDOWN);
            level.playSound(null, pos, PlatformSounds.CHICKEN_HURT, SoundSource.BLOCKS, 1F, 1F);
            return false;
        }
        PlatformPlayers.startCooldown(player, this, SUCCESS_COOLDOWN);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        VacuumLoot.drop(level, pos, player, VacuumLoot.HAND_VACUUM);
        level.playSound(null, pos, SoundEvents.IRON_GOLEM_HURT, SoundSource.BLOCKS, 1F, 1F);
        return true;
    }
}
