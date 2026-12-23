package com.tonywww.dustandash.content.machine.sender;

import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.item.PlatformItem;
import com.tonywww.dustandash.platform.item.PlatformItemData;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Remembers the block it is used on and tells an {@link ItemSender} where to send. */
public class PositionSelector extends PlatformItem {
    private static final String POSITION = "position";
    private static final int COOLDOWN = 10;

    public PositionSelector(Properties properties) {
        super(properties);
    }

    /** The remembered position, or {@code null}. */
    @Nullable
    static BlockPos getPosition(ItemStack stack) {
        CompoundTag data = PlatformItemData.read(stack);
        int[] position = data == null ? new int[0] : PlatformNbt.getIntArray(data, POSITION);
        return position.length < 3 ? null : new BlockPos(position[0], position[1], position[2]);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!context.getLevel().isClientSide()) {
            BlockPos pos = context.getClickedPos();
            CompoundTag data = PlatformItemData.getOrCreate(stack);
            data.putIntArray(POSITION, new int[]{pos.getX(), pos.getY(), pos.getZ()});
            PlatformItemData.write(stack, data);
            PlatformPlayers.startCooldown(context.getPlayer(), this, COOLDOWN);
        }
        return super.onItemUseFirst(stack, context);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable Level level, List<Component> lines) {
        BlockPos pos = getPosition(stack);
        if (pos != null && level != null && level.isClientSide()) {
            lines.add(Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
            lines.add(level.getBlockState(pos).getBlock().getName());
        }
    }
}
