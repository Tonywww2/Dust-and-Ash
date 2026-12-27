package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.reactor.CoolingCell;
import com.tonywww.dustandash.content.reactor.FissionReactorControllerContainerMenu;
import com.tonywww.dustandash.content.reactor.FissionReactorControllerEntity;
import com.tonywww.dustandash.content.reactor.FissionReactorInterfaceEntity;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.ReactorItems;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainerEntity;
import com.tonywww.dustandash.content.reactor.beam.NeutronPort;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore;
import com.tonywww.dustandash.content.reactor.simulation.ReactorOperatingState;
import com.tonywww.dustandash.content.reactor.simulation.ReactorStructureIssue;
import com.tonywww.dustandash.content.reactor.simulator.ReactorDesign;
import com.tonywww.dustandash.content.reactor.simulator.ReactorSimulator;
import com.tonywww.dustandash.content.reactor.simulator.SaveDesignPacket;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import com.tonywww.dustandash.platform.machine.IEnergyStorage;
import com.tonywww.dustandash.platform.machine.ItemStackHandler;
import com.tonywww.dustandash.platform.machine.PlatformCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/**
 * The smallest reactor is a cube of three blocks around one fuel cell, with the controller on top and the interface in the north.
 * The larger one has fuel in the eight corners of its core and cooling cells at the twelve edges between them.
 */
final class ReactorTests {
    private static final int WORK_CYCLE = 4;
    /** After this many ticks the controller has looked at every block of the reactor again. */
    private static final int SCAN = WORK_CYCLE * FissionReactorControllerEntity.CYCLES_PER_SCAN;
    /** Work cycles after which the temperature does not change any more. */
    private static final int WARM_UP = 200;

    private ReactorTests() {
    }

    static void register() {
        PlatformGameTests.register("reactor/structure", 20, ReactorTests::structure);
        PlatformGameTests.register("reactor/walls", 20, ReactorTests::walls);
        PlatformGameTests.register("reactor/runs", 20, ReactorTests::runs);
        PlatformGameTests.register("reactor/full_output", 20, ReactorTests::fullOutput);
        PlatformGameTests.register("reactor/cooled", 20, ReactorTests::cooled);
        PlatformGameTests.register("reactor/control_rods", 20, ReactorTests::controlRods);
        PlatformGameTests.register("reactor/simulator", 20, ReactorTests::simulator);
        PlatformGameTests.register("reactor/ports", 20, ReactorTests::ports);
        PlatformGameTests.register("reactor/old_slot", 20, ReactorTests::oldSlot);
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
        MachineTests.tick(controller, SCAN);
        context.checkEqual(ReactorOperatingState.WAITING_FOR_FUEL, menu.getOperatingState(), "State without fuel");

        BlockPos wall = context.center().east();
        context.level().setBlockAndUpdate(wall, Blocks.GLASS.defaultBlockState());
        MachineTests.tick(controller, SCAN);
        context.checkEqual(ReactorOperatingState.MALFORMED, menu.getOperatingState(), "State with a wrong wall");
        context.checkEqual(ReactorStructureIssue.INVALID_WALL, menu.getStructureIssue(), "What is wrong with a wall");
        context.checkEqual(wall, menu.getProblemPos(), "The wrong wall");

        BlockPos edge = context.center().offset(1, 1, 0);
        context.level().setBlockAndUpdate(edge, Blocks.IRON_BLOCK.defaultBlockState());
        MachineTests.tick(controller, SCAN);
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

    /** Neutrons leave through the ports that face away from the core, in equal shares. */
    private static void ports(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        placeInterface(context).itemStackHandler.setStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, new ItemStack(ReactorItems.U235_FUEL.get()));
        FissionReactorControllerContainerMenu menu = open(context, controller);
        placePort(context, Direction.EAST, Direction.WEST);
        NeutronContainerEntity east = NeutronTests.container(context, context.center().east(2), Direction.EAST);
        warmUp(controller);
        context.checkEqual("NONE 0 0", menu.getStructureIssue() + " " + menu.getPorts() + " " + menu.getNeutronsTaken(), "Issue, ports and neutrons with a port that faces the core");

        placePort(context, Direction.EAST, Direction.EAST);
        MachineTests.tick(controller, SCAN);
        int before = east.getNeutrons();
        MachineTests.tick(controller, 1);
        context.checkEqual("1 60 60", menu.getPorts() + " " + menu.getNeutronsTaken() + " " + (east.getNeutrons() - before), "One port, neutrons taken and stored");

        placePort(context, Direction.WEST, Direction.WEST);
        NeutronContainerEntity west = NeutronTests.container(context, context.center().west(2), Direction.WEST);
        MachineTests.tick(controller, SCAN);
        before = east.getNeutrons();
        west.setNeutrons(0);
        MachineTests.tick(controller, 1);
        context.checkEqual("2 60 30 30", menu.getPorts() + " " + menu.getNeutronsTaken() + " " + (east.getNeutrons() - before) + " " + west.getNeutrons(), "Two ports, neutrons taken and stored");
        context.level().removeBlock(east.getBlockPos(), false);
        MachineTests.tick(controller, 1);
        context.checkEqual(30, menu.getNeutronsTaken(), "Neutrons taken without the container in the east");
    }

    private static void placePort(GameTestContext context, Direction side, Direction facing) {
        context.level().setBlockAndUpdate(context.center().relative(side), ReactorBlocks.NEUTRON_PORT.get().defaultBlockState().setValue(NeutronPort.FACING, facing));
    }

    /** What lay in the neutron slot of an older version comes out, neutrons and all. */
    private static void oldSlot(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        controller.getInventory().setStackInSlot(0, new ItemStack(Items.COAL_BLOCK));
        FissionReactorControllerEntity loaded = (FissionReactorControllerEntity) context.reload(controller);
        controller.getInventory().setStackInSlot(0, ItemStack.EMPTY);
        MachineTests.tick(loaded, 2);
        context.checkEqual(1, context.level().getEntitiesOfClass(ItemEntity.class, new AABB(controllerPos(context)).inflate(2)).stream()
            .map(ItemEntity::getItem).filter(stack -> stack.is(Items.COAL_BLOCK)).mapToInt(ItemStack::getCount).sum(), "Items that came out");
        context.check(loaded.getInventory().getStackInSlot(0).isEmpty(), "Something is left in the slot");
    }

    /** Fuel becomes heat and neutrons but no energy without cooling cells, and the unit leaves an empty container. */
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
        context.check(menu.getTemperature() > 0 && menu.getTemperature() < menu.getIdealTemperature(), "The temperature jumps to " + menu.getTemperature());
        warmUp(controller);
        context.checkEqual(ReactorBalance.IDEAL_DEGREES, menu.getTemperature(), "Temperature of a lonely fuel cell");
        context.checkEqual("100 60 0", menu.getEfficiency() + " " + menu.getNeutronRate() + " " + menu.getEnergyRate(), "Efficiency, neutrons and energy");
        context.checkEqual(8, comparator(context), "Signal of the comparator at the ideal temperature");
        context.checkEqual(WARM_UP + 1, input(reactorInterface).getDamageValue(), "Wear of the fuel");

        FissionReactorControllerEntity loaded = (FissionReactorControllerEntity) context.reload(controller);
        MachineTests.tick(loaded, WORK_CYCLE);
        context.checkEqual(menu.getTemperature(), open(context, loaded).getTemperature(), "Temperature after the world was saved");

        ItemStack last = input(reactorInterface);
        last.setDamageValue(last.getMaxDamage() - 1);
        MachineTests.tick(controller, WORK_CYCLE * 2);
        context.check(input(reactorInterface).isEmpty(), "The fuel is not used up");
        context.check(reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT)
            .is(ReactorItems.EMPTY_FUEL_CONTAINER.get()), "No empty container");
        context.checkEqual(ReactorOperatingState.COOLING_DOWN, menu.getOperatingState(), "State after the fuel");
        warmUp(controller);
        context.checkEqual("0 0", menu.getTemperature() + " " + comparator(context), "Temperature and signal in the end");
    }

    /** Empty containers that find no room in the interface come out above the controller, and the reactor goes on. */
    private static void fullOutput(GameTestContext context) {
        FissionReactorControllerEntity controller = buildCooled(context);
        FissionReactorInterfaceEntity reactorInterface = (FissionReactorInterfaceEntity) context.level().getBlockEntity(context.center().north(3));
        ItemStackHandler inventory = reactorInterface.itemStackHandler;
        ItemStack empty = new ItemStack(ReactorItems.EMPTY_FUEL_CONTAINER.get());
        empty.setCount(empty.getMaxStackSize() - 1);
        inventory.setStackInSlot(FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT, empty);
        for (int unit = 0; unit < 3; unit++) {
            ItemStack last = new ItemStack(ReactorItems.U235_FUEL.get());
            last.setDamageValue(last.getMaxDamage() - 1);
            inventory.setStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, last);
            MachineTests.tick(controller, WORK_CYCLE);
            context.check(input(reactorInterface).isEmpty(), "The fuel is not used up");
        }
        context.checkEqual(empty.getMaxStackSize(), inventory.getStackInSlot(FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT).getCount(), "Containers in the full slot");
        context.checkEqual(2, context.level().getEntitiesOfClass(ItemEntity.class, new AABB(controller.getBlockPos()).inflate(2)).stream()
            .map(ItemEntity::getItem).filter(stack -> stack.is(ReactorItems.EMPTY_FUEL_CONTAINER.get())).mapToInt(ItemStack::getCount).sum(), "Containers that came out");
        FissionReactorInterfaceEntity loaded = (FissionReactorInterfaceEntity) context.reload(reactorInterface);
        context.checkEqual(empty.getMaxStackSize(), loaded.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_OUTPUT_SLOT).getCount(), "Containers after the world was saved");
    }

    private static void warmUp(FissionReactorControllerEntity controller) {
        MachineTests.tick(controller, WORK_CYCLE * WARM_UP);
    }

    private static ItemStack input(FissionReactorInterfaceEntity reactorInterface) {
        return reactorInterface.itemStackHandler.getStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT);
    }

    private static int comparator(GameTestContext context) {
        return context.comparatorSignal(controllerPos(context));
    }

    /** The larger reactor with everything it needs to run. */
    private static FissionReactorControllerEntity buildCooled(GameTestContext context) {
        BlockPos center = context.center();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
            int[] distances = {Math.abs(pos.getX() - center.getX()), Math.abs(pos.getY() - center.getY()), Math.abs(pos.getZ() - center.getZ())};
            int sides = (int) Arrays.stream(distances).filter(distance -> distance == 2).count();
            int middles = (int) Arrays.stream(distances).filter(distance -> distance == 0).count();
            Block block = sides > 1 ? ReactorBlocks.FISSION_REACTOR_CASING.get() : sides == 1 ? Blocks.IRON_BLOCK
                : middles == 0 ? ReactorBlocks.FISSION_REACTOR_FUEL_CELL.get() : middles == 1 ? ReactorBlocks.FISSION_REACTOR_COOLING_CELL.get() : Blocks.AIR;
            context.level().setBlockAndUpdate(pos, block.defaultBlockState());
        }
        ItemStackHandler inventory = MachineTests.place(context, center.north(3), ReactorBlocks.FISSION_REACTOR_INTERFACE, FissionReactorInterfaceEntity.class).itemStackHandler;
        inventory.setStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, new ItemStack(ReactorItems.U235_FUEL.get()));
        inventory.setStackInSlot(FissionReactorInterfaceEntity.COOLING_INPUT_SLOT, new ItemStack(ReactorItems.BASIC_COOLING.get()));
        return MachineTests.place(context, center.above(3), ReactorBlocks.FISSION_REACTOR_CONTROLLER, FissionReactorControllerEntity.class);
    }

    private static long glowing(GameTestContext context) {
        return BlockPos.betweenClosedStream(context.center().offset(-1, -1, -1), context.center().offset(1, 1, 1))
            .filter(pos -> context.level().getBlockState(pos).equals(ReactorBlocks.FISSION_REACTOR_COOLING_CELL.get().defaultBlockState().setValue(CoolingCell.LIT, true)))
            .count();
    }

    /** Cooling cells turn the heat into energy, and they glow as long as they do. */
    private static void cooled(GameTestContext context) {
        FissionReactorControllerEntity controller = buildCooled(context);
        FissionReactorControllerContainerMenu menu = open(context, controller);
        warmUp(controller);
        context.checkEqual(ReactorStructureIssue.NONE, menu.getStructureIssue(), "What is wrong with the structure");
        context.checkEqual("8 12 12", menu.getFuelCellCount() + " " + menu.getCoolingCellCount() + " " + menu.getWorkingCellCount(), "Fuel cells and cooling cells");
        context.checkEqual(622, menu.getNeutronRate(), "Neutrons per tick");
        context.checkEqual(47_812, menu.getEnergyRate(), "Energy per tick");
        context.checkEqual(12L, glowing(context), "Cooling cells that glow");

        IEnergyStorage energy = PlatformCapabilities.energy(controller, null).resolve().orElseThrow();
        context.checkEqual(menu.getEnergy(), energy.getEnergyStored(), "Energy on the screen");
        FissionReactorControllerEntity loaded = (FissionReactorControllerEntity) context.reload(controller);
        context.checkEqual(energy.getEnergyStored(), loaded.energyStorage.getEnergyStored(), "Energy after the world was saved");
        context.checkEqual(energy.getEnergyStored(), energy.extractEnergy(Integer.MAX_VALUE, false), "Energy taken out");
        context.checkEqual(0, energy.getEnergyStored(), "Energy left");

        BlockPos cell = context.center().offset(1, 1, 0);
        context.level().setBlockAndUpdate(cell, Blocks.STONE.defaultBlockState());
        MachineTests.tick(controller, SCAN);
        context.checkEqual("11 11", menu.getWorkingCellCount() + " " + glowing(context), "Cooling cells without the one that was replaced");

        context.level().setBlockAndUpdate(context.center().offset(2, 2, 0), Blocks.AIR.defaultBlockState());
        MachineTests.tick(loaded, WORK_CYCLE);
        context.checkEqual(0L, glowing(context), "Cooling cells that glow in a broken reactor after the world was saved");
        context.level().setBlockAndUpdate(context.center().offset(2, 2, 0), ReactorBlocks.FISSION_REACTOR_CASING.get().defaultBlockState());
        MachineTests.tick(controller, SCAN);
        context.checkEqual(11L, glowing(context), "Cooling cells that glow after the repair");
        context.level().removeBlock(context.center().above(3), false);
        context.checkEqual(0L, glowing(context), "Cooling cells that glow without a controller");
    }

    /** The control rods follow the buttons and the redstone signal, whichever is stronger, but not a wall of redstone. */
    private static void controlRods(GameTestContext context) {
        FissionReactorControllerEntity controller = build(context);
        placeInterface(context).itemStackHandler.setStackInSlot(FissionReactorInterfaceEntity.FUEL_INPUT_SLOT, new ItemStack(ReactorItems.U235_FUEL.get()));
        context.level().setBlockAndUpdate(context.center().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        ServerPlayer player = context.playerAt(controllerPos(context).above());
        try {
            var menu = (FissionReactorControllerContainerMenu) controller.createMenu(1, player.getInventory(), player);
            warmUp(controller);
            context.checkEqual("RUNNING 0 60", menu.getOperatingState() + " " + menu.getSignalRods() + " " + menu.getNeutronRate(), "On a wall of redstone");

            for (int step = 0; step < 5; step++) {
                context.check(menu.clickMenuButton(player, FissionReactorControllerContainerMenu.PUSH_RODS), "The button does nothing");
            }
            MachineTests.tick(controller, WORK_CYCLE);
            context.checkEqual("5 40", menu.getSetRods() + " " + menu.getNeutronRate(), "Control rods and neutrons after five steps");

            BlockPos lever = controllerPos(context).east();
            context.level().setBlockAndUpdate(lever, Blocks.REDSTONE_BLOCK.defaultBlockState());
            MachineTests.tick(controller, WORK_CYCLE);
            context.checkEqual("SHUT_DOWN 15 0", menu.getOperatingState() + " " + menu.getSignalRods() + " " + menu.getNeutronRate(), "With a redstone signal");
            context.level().removeBlock(lever, false);
            MachineTests.tick(controller, WORK_CYCLE);
            context.checkEqual("RUNNING 0 5", menu.getOperatingState() + " " + menu.getSignalRods() + " " + controller.getRods(), "After the redstone signal");

            context.checkEqual(5, ((FissionReactorControllerEntity) context.reload(controller)).getSetRods(), "Control rods after the world was saved");
            for (int step = 0; step < 6; step++) {
                menu.clickMenuButton(player, FissionReactorControllerContainerMenu.PULL_RODS);
            }
            context.checkEqual(0, controller.getSetRods(), "Control rods that are pulled out");
        } finally {
            context.removePlayer(player);
        }
    }

    /** The simulator keeps the design of the player and takes over a reactor that stands there. */
    private static void simulator(GameTestContext context) {
        FissionReactorControllerEntity controller = buildCooled(context);
        controller.setRods(3);
        ServerPlayer player = context.playerAt(context.center().above(4));
        try {
            ItemStack stack = new ItemStack(ReactorItems.REACTOR_SIMULATOR.get());
            context.checkEqual("... ... ... ... ... ... ... ... ... 0 -1 0", describe(stack), "Design of a new simulator");
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            ReactorCore core = ReactorCore.of(1, 2, "FC");
            new SaveDesignPacket(InteractionHand.MAIN_HAND, new ReactorDesign(core, 4, 2, 7)).apply(player);
            context.checkEqual("F C 4 2 7", describe(stack), "Saved design");
            new SaveDesignPacket(InteractionHand.OFF_HAND, new ReactorDesign(core, 0, 0, 0)).apply(player);
            context.check(player.getItemInHand(InteractionHand.OFF_HAND).isEmpty(), "A design in an empty hand");

            use(player, stack, controller.getBlockPos());
            context.checkEqual("FCF C.C FCF C.C ... C.C FCF C.C FCF 0 0 3", describe(stack), "Design of the reactor");
            context.level().setBlockAndUpdate(context.center().offset(2, 2, 0), Blocks.AIR.defaultBlockState());
            controller.setRods(9);
            use(player, stack, controller.getBlockPos());
            context.checkEqual("FCF C.C FCF C.C ... C.C FCF C.C FCF 0 0 3", describe(stack), "Design after using it on a broken reactor");
        } finally {
            context.removePlayer(player);
        }
    }

    private static void use(ServerPlayer player, ItemStack stack, BlockPos pos) {
        ((ReactorSimulator) stack.getItem()).onItemUseFirst(stack, new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    /** The rows of the core, the numbers of fuel and coolant and the control rods. */
    private static String describe(ItemStack stack) {
        ReactorDesign design = ReactorDesign.read(stack);
        return design.core().letters().replaceAll("(?<=\\G.{" + design.core().width() + "})", " ") + design.fuel() + " " + design.coolant() + " " + design.rods();
    }
}
