package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.FissionReactorControllerContainerMenu;
import com.tonywww.dustandash.content.reactor.FissionReactorControllerEntity;
import com.tonywww.dustandash.content.reactor.FissionReactorInterfaceEntity;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.simulation.NeutronSlotState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import com.tonywww.dustandash.platform.machine.IEnergyStorage;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/** The smallest reactor: a cube of three blocks around one fuel cell, with the controller on top and the interface in the north. */
final class ReactorTests {
    private static final int WORK_CYCLE = 4;

    private ReactorTests() {
    }

    static void register() {
        PlatformGameTests.register("reactor/structure", 20, ReactorTests::structure);
        PlatformGameTests.register("reactor/walls", 20, ReactorTests::walls);
        PlatformGameTests.register("reactor/runs", 20, ReactorTests::runs);
        PlatformGameTests.register("reactor/neutron_slot", 20, ReactorTests::neutronSlot);
    }

    private static BlockPos controllerPos(GameTestContext context) {
        return context.center().above(2);
    }

    private static BlockPos interfacePos(GameTestContext context) {
        return context.center().north(2);
    }

    private static FissionReactorControllerEntity build(GameTestContext context) {
        BlockPos center = context.center();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            int sides = Math.abs(pos.getX() - center.getX()) + Math.abs(pos.getY() - center.getY()) + Math.abs(pos.getZ() - center.getZ());
            Block block = switch (sides) {
                case 0 -> ReactorBlocks.FISSION_REACTOR_FUEL_CELL.get();
                case 1 -> Blocks.IRON_BLOCK;
                default -> ReactorBlocks.FISSION_REACTOR_CASING.get();
            };
            context.level().setBlockAndUpdate(pos, block.defaultBlockState());
        }
        return MachineTests.place(context, controllerPos(context), ReactorBlocks.FISSION_REACTOR_CONTROLLER, FissionReactorControllerEntity.class);
    }

    private static FissionReactorInterfaceEntity placeInterface(GameTestContext context) {
        return MachineTests.place(context, interfacePos(context), ReactorBlocks.FISSION_REACTOR_INTERFACE, FissionReactorInterfaceEntity.class);
    }

    private static FissionReactorControllerContainerMenu open(GameTestContext context, FissionReactorControllerEntity controller) {
        Player player = context.fakePlayer();
        return (FissionReactorControllerContainerMenu) controller.createMenu(1, player.getInventory(), player);
    }

    /** The controller tells what is missing and where. */
    private static void structure(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        FissionReactorControllerContainerMenu menu = open(context, controller);
        MachineTests.tick(controller, WORK_CYCLE);
        context.checkEqual(ReactorOperatingState.MISSING_INTERFACE, menu.getOperatingState(), "State without an interface");
        context.checkEqual(interfacePos(context), menu.getProblemPos(), "Place for the interface");
        context.checkEqual("1 3 1", menu.getRadius() + " " + menu.getHeight() + " " + menu.getFuelCellCount(), "Radius, height and fuel cells");

        placeInterface(context);
        MachineTests.tick(controller, WORK_CYCLE);
        context.checkEqual(ReactorOperatingState.WAITING_FOR_FUEL, menu.getOperatingState(), "State without fuel");

        BlockPos wall = context.center().east();
        context.level().setBlockAndUpdate(wall, Blocks.GLASS.defaultBlockState());
        MachineTests.tick(controller, WORK_CYCLE);
        context.checkEqual(ReactorOperatingState.MALFORMED, menu.getOperatingState(), "State with a wrong wall");
        context.checkEqual(ReactorStructureIssue.INVALID_WALL, menu.getStructureIssue(), "What is wrong with a wall");
        context.checkEqual(wall, menu.getProblemPos(), "The wrong wall");

        BlockPos edge = context.center().offset(1, 1, 0);
        context.level().setBlockAndUpdate(edge, Blocks.IRON_BLOCK.defaultBlockState());
        MachineTests.tick(controller, WORK_CYCLE);
        context.checkEqual(ReactorStructureIssue.INVALID_CASING, menu.getStructureIssue(), "What is wrong with an edge");
        context.checkEqual(edge, menu.getProblemPos(), "The wrong edge");
    }

    /** Storage blocks, gray glass and gray concrete may be mixed. */
    private static void walls(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        placeInterface(context);
        context.level().setBlockAndUpdate(context.center().east(), PlatformBlocks.byId("minecraft:gray_stained_glass").defaultBlockState());
        context.level().setBlockAndUpdate(context.center().west(), PlatformBlocks.byId("minecraft:gray_concrete").defaultBlockState());
        MachineTests.tick(controller, WORK_CYCLE);
        context.checkEqual(ReactorStructureIssue.NONE, open(context, controller).getStructureIssue(), "What is wrong with the walls");
    }

    /** The controller fills the materials of the recipes that need neutrons, and nothing else. */
    private static void neutronSlot(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        placeInterface(context).itemStackHandler.setStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, new ItemStack(ReactorItems.U235_FUEL.get()));
        FissionReactorControllerContainerMenu menu = open(context, controller);
        MachineTests.tick(controller, WORK_CYCLE);
        for (Item item : List.of(Items.COAL_BLOCK, Items.STONE, Items.IRON_INGOT, Items.NETHERITE_INGOT, MaterialItems.URANIUM_INGOT.get(),
                EquipmentItems.ROCK_SOLID.get())) {
            context.checkEqual(NeutronSlotState.ABSORBING, slotState(controller, menu, item), "Neutron slot with " + item);
        }
        for (Item item : List.of(ReactorItems.U235_FUEL.get(), ReactorItems.BASIC_COOLING.get(), EquipmentItems.NANO_MACHINE.get(), Items.GOLD_INGOT)) {
            context.checkEqual(NeutronSlotState.INVALID_ITEM, slotState(controller, menu, item), "Neutron slot with " + item);
        }
    }

    private static NeutronSlotState slotState(FissionReactorControllerEntity controller, FissionReactorControllerContainerMenu menu, Item item) {
        controller.invItemStackHandler.setStackInSlot(0, new ItemStack(item));
        MachineTests.tick(controller, WORK_CYCLE);
        return menu.getNeutronSlotState();
    }

    /** Fuel becomes heat and neutrons, neutrons become energy, and the units leave empty containers. */
    private static void runs(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        FissionReactorInterfaceEntity reactorInterface = placeInterface(context);
        FissionReactorControllerContainerMenu menu = open(context, controller);
        ItemStack fuel = new ItemStack(ReactorItems.U235_FUEL.get());
        context.check(reactorInterface.itemStackHandler.insertItem(FissionReactorInterfaceEntity.COOLING_INPUT_SLOT, fuel, true) == fuel,
            "Fuel fits into the slot for coolant");
        reactorInterface.itemStackHandler.setStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, fuel);

        MachineTests.tick(controller, WORK_CYCLE);
        context.checkEqual(ReactorOperatingState.RUNNING, menu.getOperatingState(), "State with fuel");
        context.checkEqual(1, reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT).getDamageValue(), "Wear of the fuel");
        context.check(menu.getHeat() > 0 && menu.getNeutron() > 0, "No heat or no neutrons");

        IEnergyStorage energy = PlatformCapabilities.energy(controller, null).resolve().orElseThrow();
        for (int cycle = 1; cycle < fuel.getMaxDamage() && energy.getEnergyStored() == 0; cycle++) {
            MachineTests.tick(controller, WORK_CYCLE);
        }
        context.check(energy.getEnergyStored() > 0, "No energy");
        context.checkEqual(menu.getEnergy(), energy.getEnergyStored(), "Energy on the screen");
        FissionReactorControllerEntity loaded = (FissionReactorControllerEntity) context.reload(controller);
        context.checkEqual(energy.getEnergyStored(), loaded.energyStorage.getEnergyStored(), "Energy after the world was saved");
        context.checkEqual(energy.getEnergyStored(), energy.extractEnergy(Integer.MAX_VALUE, false), "Energy taken out");
        context.checkEqual(0, energy.getEnergyStored(), "Energy left");

        ItemStack last = reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT);
        last.setDamageValue(last.getMaxDamage() - 1);
        MachineTests.tick(controller, WORK_CYCLE * 2);
        context.check(reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT).isEmpty(), "The fuel is not used up");
        context.check(reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT)
            .is(ReactorItems.EMPTY_FUEL_CONTAINER.get()), "No empty container");
        context.checkEqual(ReactorOperatingState.COOLING_DOWN, menu.getOperatingState(), "State after the fuel");
    }
}
