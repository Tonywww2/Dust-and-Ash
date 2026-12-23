package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Supplier;

/** What all machines have in common, and helpers for the tests of single machines. */
final class MachineTests {
    private static final List<Supplier<Block>> MACHINES = List.of(
        MachineBlocks.INTEGRATED_BLOCK, MachineBlocks.ASH_COLLECTOR, MachineBlocks.MILLING_MACHINE, MachineBlocks.CENTRIFUGE, MachineBlocks.IONIZER,
        MachineBlocks.ITEM_SENDER, MachineBlocks.AUTOMATIC_MILLING_RECYCLER, ReactorBlocks.FISSION_REACTOR_CONTROLLER,
        ReactorBlocks.FISSION_REACTOR_INTERFACE);

    private MachineTests() {
    }

    static void register() {
        PlatformGameTests.register("machine/reload", 20, MachineTests::reload);
        PlatformGameTests.register("machine/integrated_block", 20, MachineTests::integratedBlock);
    }

    /** The items of a machine are still there after the world was saved, and its neighbours can reach them. */
    private static void reload(GameTestContext context) {
        for (Supplier<Block> machine : MACHINES) {
            BlockEntity before = place(context, context.center(), machine, BlockEntity.class);
            String name = before.getBlockState().toString();
            items(before, null).insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false);
            ItemStack stored = items(before, null).getStackInSlot(0);
            ItemStack loaded = items(context.reload(before), null).getStackInSlot(0);
            context.check(PlatformItems.sameStack(stored, loaded) && stored.getCount() == loaded.getCount(), name + " lost " + stored);
        }
        BlockEntity controller = place(context, context.center(), ReactorBlocks.FISSION_REACTOR_CONTROLLER, BlockEntity.class);
        context.check(PlatformCapabilities.energy(controller, null).isPresent(), "The reactor offers no energy");
    }

    /** The integrated block collects materials that lie around it, and nothing else. */
    private static void integratedBlock(GameTestContext context) {
        BlockEntity block = place(context, context.center(), MachineBlocks.INTEGRATED_BLOCK, BlockEntity.class);
        List<Item> items = List.of(Items.REDSTONE, Items.BOWL, ElementItems.METAL_DUST.get(), Items.IRON_BLOCK);
        BlockPos pos = context.center();
        for (Item item : items) {
            context.level().addFreshEntity(new ItemEntity(context.level(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                new ItemStack(item), 0, 0, 0));
        }
        tick(block, 4);
        for (Item item : items) {
            context.checkEqual(item == Items.IRON_BLOCK ? 1 : 0, dropped(context, item), "Left of " + item);
        }
        context.checkEqual(items.size() - 1, count(items(block, null)), "Items collected");
    }

    static <T extends BlockEntity> T place(GameTestContext context, BlockPos pos, Supplier<Block> block, Class<T> type) {
        context.level().setBlockAndUpdate(pos, block.get().defaultBlockState());
        BlockEntity blockEntity = context.level().getBlockEntity(pos);
        context.check(type.isInstance(blockEntity), "At " + block.get() + " is " + blockEntity);
        return type.cast(blockEntity);
    }

    /** The slots the block offers its neighbours; without a side those for its own screen. */
    static IItemHandler items(BlockEntity blockEntity, Direction side) {
        return PlatformCapabilities.items(blockEntity, side).resolve().orElseThrow();
    }

    /** Lets time pass for a single block, as the world would. */
    @SuppressWarnings("unchecked")
    static <T extends BlockEntity> void tick(T blockEntity, int ticks) {
        Level level = blockEntity.getLevel();
        BlockEntityTicker<T> ticker = blockEntity.getBlockState().getTicker(level, (BlockEntityType<T>) blockEntity.getType());
        for (int tick = 0; tick < ticks; tick++) {
            ticker.tick(level, blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity);
        }
    }

    /** How many of {@code item} lie around the middle of the test's area. */
    static int dropped(GameTestContext context, Item item) {
        return context.level().getEntitiesOfClass(ItemEntity.class, new AABB(context.center()).inflate(2)).stream()
            .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    static int count(IItemHandler slots) {
        int count = 0;
        for (int slot = 0; slot < slots.getSlots(); slot++) {
            count += slots.getStackInSlot(slot).getCount();
        }
        return count;
    }
}
