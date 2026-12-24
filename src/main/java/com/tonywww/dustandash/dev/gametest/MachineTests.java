package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineItems;
import com.tonywww.dustandash.content.machine.sender.ItemSenderEntity;
import com.tonywww.dustandash.content.machine.sender.PositionSelector;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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
        PlatformGameTests.register("machine/item_sender", 20, MachineTests::itemSender);
        PlatformGameTests.register("machine/item_sender_saved", 20, MachineTests::itemSenderSaved);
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

    /** The item sender keeps its placeholders, whether it sends to a machine of the mod or to a vanilla container. */
    private static void itemSender(GameTestContext context) {
        BlockPos target = context.center().east();
        ItemSenderEntity sender = placeSender(context, target, 3, 4);
        IItemHandler contents = items(sender, null);
        contents.insertItem(1, new ItemStack(MachineItems.PLACEHOLDER.get()), false);
        contents.insertItem(2, new ItemStack(Items.IRON_INGOT, 2), false);
        for (Supplier<Block> receiver : List.<Supplier<Block>>of(MachineBlocks.MILLING_MACHINE, () -> Blocks.CHEST)) {
            IItemHandler received = items(place(context, target, receiver, BlockEntity.class), null);
            tick(sender, 4);
            context.check(received.getStackInSlot(4).is(Items.IRON_INGOT), "No iron ingot in " + receiver.get());
            context.checkEqual(1, count(received), "Items in " + receiver.get());
        }
        context.check(contents.getStackInSlot(1).is(MachineItems.PLACEHOLDER.get()), "The placeholder is gone");
        context.check(contents.getStackInSlot(2).isEmpty(), "An iron ingot was not sent");
    }

    /** What was sent into another chunk does not come back when the sender's chunk is loaded again. */
    private static void itemSenderSaved(GameTestContext context) {
        // Above the areas of the other tests, where nothing clears what an earlier run left.
        BlockPos target = context.center().offset(16, 2 * PlatformGameTests.AREA_SIZE, 0);
        ItemSenderEntity sender = placeSender(context, target, 3, -1);
        IItemHandler contents = items(sender, null);
        contents.insertItem(1, new ItemStack(Items.IRON_INGOT, 2), false);
        for (Supplier<Block> receiver : List.<Supplier<Block>>of(MachineBlocks.MILLING_MACHINE, () -> Blocks.CHEST)) {
            context.level().removeBlock(target, false);
            IItemHandler received = items(place(context, target, receiver, BlockEntity.class), null);
            boolean saved = context.isSavedAfter(sender.getBlockPos(), () -> tick(sender, 4));
            context.checkEqual(1, count(received), "Items in " + receiver.get());
            context.check(saved, "The world does not save that an item left for " + receiver.get());
        }
        context.level().removeBlock(target, false);
    }

    /** An item sender in the middle of the area whose first two slots go to those of the block at {@code target}. */
    private static ItemSenderEntity placeSender(GameTestContext context, BlockPos target, int first, int second) {
        ItemStack selector = new ItemStack(MachineItems.POSITION_SELECTOR.get());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
        ((PositionSelector) selector.getItem()).onItemUseFirst(selector, new UseOnContext(context.fakePlayer(), InteractionHand.MAIN_HAND, hit));
        ItemSenderEntity sender = place(context, context.center(), MachineBlocks.ITEM_SENDER, ItemSenderEntity.class);
        sender.setTargetSlots(new byte[]{(byte) first, (byte) second, -1, -1});
        items(sender, null).insertItem(0, selector, false);
        return sender;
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
