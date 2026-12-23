package com.tonywww.dustandash.core.machine;

import com.tonywww.dustandash.platform.machine.PlatformBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
public class SyncedBlockEntity extends PlatformBlockEntity {
    public SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }
}
