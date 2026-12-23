package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecyclerEntity;
import com.tonywww.dustandash.content.machine.milling.AutomaticMillingRecyclerMenu;
import com.tonywww.dustandash.content.machine.milling.MillingMachineEntity;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.core.machine.MachineBlock;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.machine.IItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.function.Supplier;

/** The automatic milling recycler takes scraps out of the switched off cells of the milling machine behind it. */
final class RecyclerTests {
    /** Where the 25 cells of a milling machine begin. */
    private static final int GRID_START = 3;
    private static final int CELLS = 25;
    private static final int WORK_CYCLE = 4;
    private static final int FULL = AutomaticMillingRecyclerEntity.INVENTORY_SIZE * 64;

    private RecyclerTests() {
    }

    static void register() {
        PlatformGameTests.register("recycler/connection", 20, RecyclerTests::connection);
        PlatformGameTests.register("recycler/sides", 20, RecyclerTests::sides);
        PlatformGameTests.register("recycler/collects", 20, RecyclerTests::collects);
        PlatformGameTests.register("recycler/full", 20, RecyclerTests::full);
        PlatformGameTests.register("recycler/reload", 20, RecyclerTests::reload);
        PlatformGameTests.register("recycler/menu", 20, RecyclerTests::menu);
        PlatformGameTests.register("recycler/drops", 20, RecyclerTests::drops);
    }

    /** A recycler in the middle of the area that looks to the north, so its milling machine is in the south. */
    private static AutomaticMillingRecyclerEntity place(GameTestContext context) {
        return MachineTests.place(context, context.center(), MachineBlocks.AUTOMATIC_MILLING_RECYCLER, AutomaticMillingRecyclerEntity.class);
    }

    private static MillingMachineEntity placeMill(GameTestContext context, Direction side) {
        return MachineTests.place(context, context.center().relative(side), MachineBlocks.MILLING_MACHINE, MillingMachineEntity.class);
    }

    private static ItemStack scrap(int count) {
        return new ItemStack(MaterialItems.IRON_SCRAP.get(), count);
    }

    /** With milling machines all around it only ever uses the one behind it. */
    private static void connection(GameTestContext context) {
        BlockPos pos = context.center();
        AutomaticMillingRecyclerEntity recycler = place(context);
        for (Direction side : Direction.values()) {
            placeMill(context, side);
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos behind = pos.relative(facing.getOpposite());
            context.level().setBlockAndUpdate(pos, recycler.getBlockState().setValue(MachineBlock.FACING, facing));
            context.check(recycler.getConnectedMill() == context.level().getBlockEntity(behind), "Facing " + facing + " it uses another machine");
            context.level().setBlockAndUpdate(behind, Blocks.AIR.defaultBlockState());
            context.check(recycler.getConnectedMill() == null, "Without the machine behind it, it uses another one");
            placeMill(context, facing.getOpposite());
        }
    }

    private static void sides(GameTestContext context) {
        AutomaticMillingRecyclerEntity recycler = place(context);
        for (Direction side : Direction.values()) {
            IItemHandler slots = MachineTests.items(recycler, side);
            context.check(slots.insertItem(0, new ItemStack(Items.DIAMOND, 2), false).isEmpty(), "Nothing goes in from " + side);
            context.checkEqual(2, slots.extractItem(0, 2, false).getCount(), "What comes out at " + side);
        }
    }

    private static void collects(GameTestContext context) {
        AutomaticMillingRecyclerEntity recycler = place(context);
        MillingMachineEntity mill = placeMill(context, Direction.SOUTH);
        MillingMachineEntity other = placeMill(context, Direction.EAST);
        other.invItemStackHandler.setStackInSlot(GRID_START, scrap(1));
        for (int cell = 0; cell < CELLS; cell++) {
            context.check(recycler.isSlotEnabled(cell), "Cell " + cell + " is off");
        }
        List<Supplier<Item>> scraps = List.of(MaterialItems.IRON_SCRAP, MaterialItems.REDSTONE_SCRAP, MaterialItems.ASH_STEEL_SCRAP,
            MaterialItems.CARBON_FIBER_SCRAP, MaterialItems.TITANIUM_PLATE_SCRAP);
        for (int cell = 0; cell < scraps.size(); cell++) {
            ItemStack stack = new ItemStack(scraps.get(cell).get());
            context.check(stack.is(ModTags.Items.SCRAPS), stack + " is no scrap");
            mill.invItemStackHandler.setStackInSlot(GRID_START + cell, stack);
            recycler.setSlotEnabled(cell, false);
        }
        // The last cell needs the highest bit. The cell after the scraps stays on, the next one is off but has no scrap.
        recycler.setSlotEnabled(CELLS - 1, false);
        mill.invItemStackHandler.setStackInSlot(GRID_START + CELLS - 1, scrap(1));
        mill.invItemStackHandler.setStackInSlot(GRID_START + 5, scrap(1));
        recycler.setSlotEnabled(6, false);
        mill.invItemStackHandler.setStackInSlot(GRID_START + 6, new ItemStack(Items.DIAMOND));
        for (int slot = 0; slot < GRID_START; slot++) {
            mill.invItemStackHandler.setStackInSlot(slot, scrap(1));
        }

        MachineTests.tick(recycler, WORK_CYCLE);
        for (int slot = 0; slot < GRID_START + CELLS; slot++) {
            boolean taken = slot >= GRID_START && slot < GRID_START + scraps.size() || slot == GRID_START + CELLS - 1;
            boolean kept = slot < GRID_START || slot == GRID_START + 5 || slot == GRID_START + 6;
            context.checkEqual(kept ? 1 : 0, mill.invItemStackHandler.getStackInSlot(slot).getCount(), (taken ? "Left" : "Kept") + " in slot " + slot);
        }
        context.checkEqual(scraps.size() + 1, MachineTests.count(recycler.getInventory()), "Collected scraps");
        context.checkEqual(1, other.invItemStackHandler.getStackInSlot(GRID_START).getCount(), "Scraps in another machine");
    }

    /** It takes only what it has room for. */
    private static void full(GameTestContext context) {
        AutomaticMillingRecyclerEntity recycler = place(context);
        MillingMachineEntity mill = placeMill(context, Direction.SOUTH);
        fill(recycler);
        recycler.setSlotEnabled(0, false);
        mill.invItemStackHandler.setStackInSlot(GRID_START, scrap(1));
        MachineTests.tick(recycler, WORK_CYCLE);
        context.checkEqual(1, mill.invItemStackHandler.getStackInSlot(GRID_START).getCount(), "Scraps left by a full recycler");

        int last = AutomaticMillingRecyclerEntity.INVENTORY_SIZE - 1;
        recycler.getInventory().setStackInSlot(last, scrap(63));
        MachineTests.tick(recycler, WORK_CYCLE);
        context.check(mill.invItemStackHandler.getStackInSlot(GRID_START).isEmpty(), "There was room for the scrap");
        context.checkEqual(64, recycler.getInventory().getStackInSlot(last).getCount(), "The last stack");
    }

    private static void fill(AutomaticMillingRecyclerEntity recycler) {
        for (int slot = 0; slot < AutomaticMillingRecyclerEntity.INVENTORY_SIZE; slot++) {
            recycler.getInventory().setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
    }

    private static void reload(GameTestContext context) {
        AutomaticMillingRecyclerEntity recycler = place(context);
        AutomaticMillingRecyclerEntity untouched = (AutomaticMillingRecyclerEntity) context.reload(recycler);
        context.check(untouched.isSlotEnabled(CELLS - 1), "New cells are off");
        fill(recycler);
        recycler.setSlotEnabled(0, false);
        recycler.setSlotEnabled(CELLS - 1, false);
        AutomaticMillingRecyclerEntity loaded = (AutomaticMillingRecyclerEntity) context.reload(recycler);
        context.check(!loaded.isSlotEnabled(0) && !loaded.isSlotEnabled(CELLS - 1) && loaded.isSlotEnabled(5), "The cells changed");
        context.checkEqual(FULL, MachineTests.count(loaded.getInventory()), "Stored items");
    }

    private static void menu(GameTestContext context) {
        BlockPos pos = context.center();
        AutomaticMillingRecyclerEntity recycler = place(context);
        placeMill(context, Direction.SOUTH);
        recycler.setSlotEnabled(CELLS - 1, false);
        ServerPlayer player = context.fakePlayer();
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        AutomaticMillingRecyclerMenu menu = (AutomaticMillingRecyclerMenu) recycler.createMenu(7, player.getInventory(), player);
        context.check(menu.stillValid(player), "A menu with a machine closes");
        context.checkEqual(AutomaticMillingRecyclerEntity.INVENTORY_SIZE + 36, menu.slots.size(), "Slots");

        int[] received = new int[CELLS];
        menu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu changed, int slot, ItemStack stack) {
            }

            @Override
            public void dataChanged(AbstractContainerMenu changed, int cell, int value) {
                received[cell] = value;
            }
        });
        context.check(received[CELLS - 1] == 0 && received[5] == 1, "The player sees wrong cells at first");
        context.checkEqual(CELLS - 1, context.sendButton(menu.containerId, CELLS - 1), "The number of the last button");
        context.check(menu.clickMenuButton(player, CELLS - 1) && received[CELLS - 1] == 1, "The last cell was not switched on");
        context.check(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, CELLS), "There are buttons without a cell");
        AutomaticMillingRecyclerMenu second = (AutomaticMillingRecyclerMenu) recycler.createMenu(8, player.getInventory(), player);
        context.check(second.isSlotEnabled(CELLS - 1), "A second player sees something else");
        context.check(menu.clickMenuButton(player, CELLS - 1) && !second.isSlotEnabled(CELLS - 1), "A second player does not see the change");

        player.setPos(pos.getX() + 100, pos.getY(), pos.getZ());
        context.check(!menu.stillValid(player) && !menu.clickMenuButton(player, CELLS - 1), "It works from far away");
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        context.level().setBlockAndUpdate(pos.south(), Blocks.AIR.defaultBlockState());
        context.check(!menu.stillValid(player) && !menu.clickMenuButton(player, CELLS - 1), "It works without a machine");
        context.check(recycler.createMenu(9, player.getInventory(), player) == null, "It opens without a machine");
        placeMill(context, Direction.SOUTH);
        context.check(menu.stillValid(player), "It does not work again");
        context.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        context.check(!menu.stillValid(player), "It works after the block is gone");
    }

    private static void drops(GameTestContext context) {
        BlockPos pos = context.center();
        fill(place(context));
        context.level().destroyBlock(pos, false);
        context.checkEqual(FULL, MachineTests.dropped(context, Items.COBBLESTONE), "Dropped items");
    }
}
