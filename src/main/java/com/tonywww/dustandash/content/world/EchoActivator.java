package com.tonywww.dustandash.content.world;

import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Objects;

/** Makes a sculk shrieker able to summon the warden, and turns a cake into such a shrieker. */
public class EchoActivator extends PlatformItem {
    public EchoActivator(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide()) {
            Player player = Objects.requireNonNull(context.getPlayer());
            BlockPos pos = context.getClickedPos();
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.SCULK_SHRIEKER) && !state.getValue(BlockStateProperties.CAN_SUMMON)) {
                activate(level, pos, state, stack, player);
            } else if (state.is(Blocks.CAKE)) {
                activate(level, pos, Blocks.SCULK_SHRIEKER.defaultBlockState(), stack, player);
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    private static void activate(Level level, BlockPos pos, BlockState shrieker, ItemStack stack, Player player) {
        level.setBlock(pos, shrieker.setValue(BlockStateProperties.CAN_SUMMON, true), 3);
        PlatformItems.damageItem(stack, 1, player, player.getUsedItemHand());
    }
}
