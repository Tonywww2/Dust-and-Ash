package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

import java.util.Objects;

/** Always sucks up a block of dust, but runs on dust with energy from the player's inventory. */
public class IronVacuum extends PlatformItem {
    private static final int COOLDOWN = 5;

    public IronVacuum(Properties properties) {
        super(properties, Items.IRON_INGOT);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            Player player = Objects.requireNonNull(context.getPlayer());
            if (!PlatformPlayers.isOnCooldown(player, this)) {
                if (suckUp(level, context.getClickedPos(), player)) {
                    PlatformItems.damageItem(stack, 1, player, player.getUsedItemHand());
                    level.playSound(null, context.getClickedPos(), SoundEvents.ZOMBIE_VILLAGER_HURT, SoundSource.BLOCKS, 1F, 1F);
                } else {
                    level.playSound(null, context.getClickedPos(), SoundEvents.SKELETON_HURT, SoundSource.BLOCKS, 1F, 1F);
                }
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    private boolean suckUp(ServerLevel level, BlockPos pos, Player player) {
        if (!level.getBlockState(pos).is(WorldBlocks.DUST.get())) {
            return false;
        }
        for (ItemStack fuel : player.inventoryMenu.getItems()) {
            if (fuel.is(MaterialItems.DUST_WITH_ENERGY.get())) {
                if (level.getRandom().nextDouble() < WorldConfig.VACUUMS.ironVacuumConsumeRate.get()) {
                    fuel.shrink(1);
                }
                PlatformPlayers.startCooldown(player, this, COOLDOWN);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                VacuumLoot.drop(level, pos, player, VacuumLoot.IRON_VACUUM);
                return true;
            }
        }
        PlatformPlayers.startCooldown(player, this, COOLDOWN);
        return false;
    }
}
