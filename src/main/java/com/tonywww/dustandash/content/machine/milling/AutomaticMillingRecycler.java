package com.tonywww.dustandash.content.machine.milling;

import com.tonywww.dustandash.content.machine.MachineBlockEntities;
import com.tonywww.dustandash.core.machine.MachineBlock;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Attached to a milling machine, it takes scraps out of the grid cells the player chooses. */
public class AutomaticMillingRecycler extends MachineBlock<AutomaticMillingRecyclerEntity> {
    public AutomaticMillingRecycler(Properties properties) {
        super(properties, AutomaticMillingRecycler::new, AutomaticMillingRecyclerEntity.class,
            MachineBlockEntities.AUTOMATIC_MILLING_RECYCLER_ENTITY, AutomaticMillingRecyclerEntity::tick);
    }

    @Override
    protected InteractionResult onMachineUse(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof AutomaticMillingRecyclerEntity recycler && recycler.getConnectedMill() != null) {
            return super.onMachineUse(state, level, pos, player, hit);
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        PlatformPlayers.showOverlayMessage(player, Component.translatable("message.dustandash.recycler.no_mill"));
        return InteractionResult.CONSUME;
    }
}
