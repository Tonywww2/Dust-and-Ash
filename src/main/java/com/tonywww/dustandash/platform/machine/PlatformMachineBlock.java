package com.tonywww.dustandash.platform.machine;

import com.tonywww.dustandash.platform.item.BlockTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import java.util.function.Function;
//? if forge {
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraftforge.network.NetworkHooks;
//?}
//? if neoforge && <26.4 {
/*import com.mojang.serialization.MapCodec;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
*///?}
//? if >=26.1 {
/*import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
*///?}

/**
 * Base of machine blocks: use, menu, tooltip and removal behind the same signatures on every node. A machine is used by a right
 * click with any item that does not act first.
 */
public abstract class PlatformMachineBlock extends BaseEntityBlock implements BlockTooltip {
    //? if neoforge && <26.4 {
    /*private final MapCodec<? extends BaseEntityBlock> codec;
    *///?}

    protected PlatformMachineBlock(Properties properties, Function<Properties, ? extends PlatformMachineBlock> factory) {
        super(properties);
        //? if neoforge && <26.4 {
        /*this.codec = simpleCodec(factory);
        *///?}
    }

    /** A player uses the block; runs on both sides. */
    protected abstract InteractionResult onMachineUse(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit);

    /** Another block replaces this one and the block entity is still there: drop the contents. */
    protected abstract void onMachineRemoved(Level level, BlockPos pos);

    /** Whether a comparator can read the machine, see {@link #comparatorSignal}. */
    protected boolean hasComparatorSignal() {
        return false;
    }

    /** What a comparator reads, from 0 to 15. Call {@code level.updateNeighbourForOutputSignal} when it changes. */
    protected int comparatorSignal(Level level, BlockPos pos) {
        return 0;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return hasComparatorSignal();
    }

    //? if <26.1 {
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return comparatorSignal(level, pos);
    }
    //?} else {
    /*@Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return comparatorSignal(level, pos);
    }
    *///?}

    @Override
    public void appendTooltip(ItemStack stack, List<Component> tooltip) {
    }

    /** Opens the menu of the block at {@code pos}; the client gets the position and finds the block entity itself. */
    protected static void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos) {
        //? if forge {
        NetworkHooks.openScreen(player, provider, pos);
        //?}
        //? if neoforge && <26.1 {
        /*player.openMenu(provider, pos);
        *///?}
        //? if >=26.1 {
        /*player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player user) {
                return provider.createMenu(id, inventory, user);
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
                buffer.writeBlockPos(pos);
            }
        });
        *///?}
    }

    //? if forge {
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return onMachineUse(state, level, pos, player, hit);
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        appendTooltip(stack, tooltip);
    }
    //?} else {
    /*@Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return onMachineUse(state, level, pos, player, hit);
    }
    *///?}

    //? if neoforge && <26.4 {
    /*@Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }
    *///?}

    //? if neoforge && <26.1 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendTooltip(stack, tooltip);
    }
    *///?}

    //? if <26.1 {
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (state.is(newState.getBlock())) {
            return;
        }
        onMachineRemoved(level, pos);
        super.onRemove(state, level, pos, newState, moving);
    }
    //?}
}
