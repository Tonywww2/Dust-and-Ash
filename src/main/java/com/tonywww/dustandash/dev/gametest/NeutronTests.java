package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.beam.ContainerGrade;
import com.tonywww.dustandash.content.reactor.beam.CrystalBend;
import com.tonywww.dustandash.content.reactor.beam.NeutronBeam;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainerEntity;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainerMenu;
import com.tonywww.dustandash.content.reactor.beam.NeutronGuide;
import com.tonywww.dustandash.core.machine.MachineBlock;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** How neutrons fly, and what the containers do with them. Beams start in the south and fly to a container in the north. */
final class NeutronTests {
    private static final int NEUTRONS = 1000;
    private static final int HALF_LIFE_TICKS = 12_000;

    private NeutronTests() {
    }

    static void register() {
        PlatformGameTests.register("neutron/guide", 20, NeutronTests::guide);
        PlatformGameTests.register("neutron/gap", 20, NeutronTests::gap);
        PlatformGameTests.register("neutron/bend", 20, NeutronTests::bend);
        PlatformGameTests.register("neutron/bend_placed", 20, NeutronTests::bendPlaced);
        PlatformGameTests.register("neutron/reach", 20, NeutronTests::reach);
        PlatformGameTests.register("neutron/strike", 60, NeutronTests::strike);
        PlatformGameTests.register("neutron/container", 20, NeutronTests::container);
        PlatformGameTests.register("neutron/ring", 20, NeutronTests::ring);
        PlatformGameTests.register("neutron/decay", 20, NeutronTests::decay);
        PlatformGameTests.register("neutron/unattended", 60, NeutronTests::unattended);
    }

    /** A plain container that neutrons enter which fly in {@code direction}. */
    static NeutronContainerEntity container(GameTestContext context, BlockPos pos, Direction direction) {
        return container(context, pos, direction, ReactorBlocks.NEUTRON_CONTAINER);
    }

    private static NeutronContainerEntity container(GameTestContext context, BlockPos pos, Direction direction, Supplier<Block> block) {
        NeutronContainerEntity container = MachineTests.place(context, pos, block, NeutronContainerEntity.class);
        context.level().setBlockAndUpdate(pos, block.get().defaultBlockState().setValue(MachineBlock.FACING, direction));
        return container;
    }

    private static BlockPos start(GameTestContext context) {
        return context.center().south(4);
    }

    /** Sends fresh neutrons north. Returns how many of them are used and how many arrive in {@code target}. */
    private static String send(GameTestContext context, NeutronContainerEntity target) {
        target.setNeutrons(0);
        int used = NeutronBeam.send(context.level(), start(context), Direction.NORTH, NEUTRONS, true);
        return used + " " + target.getNeutrons();
    }

    private static void fill(GameTestContext context, int blocks, BlockState state) {
        for (int distance = 1; distance <= blocks; distance++) {
            context.level().setBlockAndUpdate(start(context).north(distance), state);
        }
    }

    private static BlockState guide(Direction.Axis axis) {
        return ReactorBlocks.NEUTRON_GUIDE.get().defaultBlockState().setValue(NeutronGuide.AXIS, axis);
    }

    /** Nothing is lost in a guide, but it is open at its ends only, and so is a container. */
    private static void guide(GameTestContext context) {
        NeutronContainerEntity target = container(context, start(context).north(5), Direction.NORTH);
        fill(context, 4, guide(Direction.Axis.Z));
        context.checkEqual("1000 1000", send(context, target), "Through guides");
        context.level().setBlockAndUpdate(start(context).north(2), guide(Direction.Axis.X));
        context.checkEqual("0 0", send(context, target), "Against the side of a guide");
        context.level().setBlockAndUpdate(start(context).north(2), guide(Direction.Axis.Z));
        target = container(context, target.getBlockPos(), Direction.EAST);
        context.checkEqual("0 0", send(context, target), "Against the side of a container");
    }

    /** Metal and stone let neutrons pass as well as air does, water does not. After three blocks there is no beam any more. */
    private static void gap(GameTestContext context) {
        NeutronContainerEntity target = container(context, start(context).north(4), Direction.NORTH);
        for (Block block : List.of(Blocks.AIR, Blocks.STONE, Blocks.IRON_BLOCK)) {
            fill(context, 3, block.defaultBlockState());
            context.checkEqual("1000 941", send(context, target), "Through " + block);
        }
        for (Block block : List.of(Blocks.WATER, Blocks.ICE, Blocks.BLUE_ICE)) {
            context.level().setBlockAndUpdate(start(context).north(2), block.defaultBlockState());
            context.checkEqual("0 0", send(context, target), "Through " + block);
        }
        fill(context, 4, Blocks.AIR.defaultBlockState());
        target = container(context, start(context).north(5), Direction.NORTH);
        context.checkEqual("0 0", send(context, target), "Through four blocks of air");
        context.level().setBlockAndUpdate(start(context).north(3), guide(Direction.Axis.Z));
        context.checkEqual("1000 941", send(context, target), "Through three blocks of air and a guide");
    }

    /** A bend leads from each of its two openings to the other, whichever they are, and turns with the world around it. */
    private static void bend(GameTestContext context) {
        CrystalBend block = (CrystalBend) ReactorBlocks.CRYSTAL_BEND.get();
        for (Direction first : Direction.values()) {
            for (Direction second : Direction.values()) {
                if (first.getAxis() == second.getAxis()) {
                    continue;
                }
                BlockState state = block.between(first, second);
                context.checkEqual(second, block.lead(state, first.getOpposite()), "From " + first + " in " + state);
                context.checkEqual(first, block.lead(state, second.getOpposite()), "From " + second + " in " + state);
                context.checkEqual(null, block.lead(state, first), "From the back of " + first + " in " + state);
                BlockState turned = state.rotate(Rotation.CLOCKWISE_90);
                Direction left = Rotation.CLOCKWISE_90.rotate(first);
                context.checkEqual(Rotation.CLOCKWISE_90.rotate(second), block.lead(turned, left.getOpposite()), "Turned " + state);
            }
        }
        BlockPos corner = start(context).north();
        context.level().setBlockAndUpdate(corner, block.between(Direction.SOUTH, Direction.EAST));
        NeutronContainerEntity target = container(context, corner.east(), Direction.EAST);
        context.checkEqual("1000 800", send(context, target), "Around a corner");
    }

    /** A bend that is placed opens to the block behind it and to a guide beside it. An empty hand turns the opening beside it all around. */
    private static void bendPlaced(GameTestContext context) {
        CrystalBend block = (CrystalBend) ReactorBlocks.CRYSTAL_BEND.get();
        BlockPos pos = context.center();
        context.level().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        context.level().setBlockAndUpdate(pos.west(), guide(Direction.Axis.X));
        ServerPlayer player = context.playerAt(pos.south(2));
        try {
            BlockHitResult floor = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, 0.5, 0), Direction.UP, pos.below(), false);
            BlockState placed = block.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), floor));
            context.checkEqual(block.between(Direction.DOWN, Direction.WEST), placed, "A bend between the floor and a guide in the west");
            context.level().setBlockAndUpdate(pos, placed);
            Set<Direction> openings = new HashSet<>();
            for (int turn = 0; turn < 4; turn++) {
                player.gameMode.useItemOn(player, context.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                openings.add(CrystalBend.second(context.level().getBlockState(pos)));
            }
            context.checkEqual(Set.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST), openings, "Openings after four turns");
            context.checkEqual(placed, context.level().getBlockState(pos), "The bend after four turns");
        } finally {
            context.removePlayer(player);
        }
    }

    /** The longest beam. It stands upright, because the area of the test is not that wide. */
    private static void reach(GameTestContext context) {
        BlockPos start = context.center().above(PlatformGameTests.AREA_SIZE);
        BlockPos corner = start.above(NeutronBeam.REACH);
        CrystalBend bend = (CrystalBend) ReactorBlocks.CRYSTAL_BEND.get();
        for (int distance = 1; distance < NeutronBeam.REACH; distance++) {
            context.level().setBlockAndUpdate(start.above(distance), guide(Direction.Axis.Y));
        }
        context.level().setBlockAndUpdate(corner, bend.between(Direction.DOWN, Direction.NORTH));
        NeutronContainerEntity target = container(context, corner.north(), Direction.NORTH);
        int far = NeutronBeam.send(context.level(), start, Direction.UP, NEUTRONS, true);
        int tooFar = NeutronBeam.send(context.level(), start.below(), Direction.UP, NEUTRONS, true);
        for (int distance = 1; distance <= NeutronBeam.REACH; distance++) {
            context.level().removeBlock(start.above(distance), false);
        }
        context.level().removeBlock(target.getBlockPos(), false);
        context.checkEqual("1000 0 800", far + " " + tooFar + " " + target.getNeutrons(), "Through 64 blocks, through 65 blocks, stored");
    }

    /** Whoever stands in an open beam gets hurt, but only while neutrons fly. */
    private static void strike(GameTestContext context) {
        context.level().setBlockAndUpdate(context.center().below(), Blocks.STONE.defaultBlockState());
        LivingEntity target = context.target();
        NeutronContainerEntity source = container(context, context.center().south(2), Direction.NORTH);
        BlockPos end = context.center().north(2);
        source.setNeutrons(NeutronContainerEntity.CAPACITY);
        context.later(12, () -> {
            context.checkEqual(target.getMaxHealth(), target.getHealth(), "Health without a beam");
            ChamberTests.busy(context, end, Direction.NORTH);
            context.later(12, () -> {
                // The chamber takes 512 neutrons in a tick, which make 8 points of damage every 10 ticks, and some more are lost on the way.
                float lost = target.getMaxHealth() - target.getHealth();
                context.check(lost >= 8 && lost < 18, "Lost health: " + lost);
            });
        });
    }

    /** A container keeps what a reactor sends and gives only as much as somebody needs. */
    private static void container(GameTestContext context) {
        NeutronContainerEntity container = container(context, start(context).north(), Direction.NORTH);
        NeutronContainerEntity next = container(context, start(context).north(2), Direction.NORTH);
        context.checkEqual("1000 1000", send(context, container), "Neutrons of a reactor");
        context.checkEqual(0, NeutronBeam.send(context.level(), start(context), Direction.NORTH, NEUTRONS, false), "Neutrons of a container");
        container.setNeutrons(NeutronContainerEntity.CAPACITY - 300);
        NeutronBeam.send(context.level(), start(context), Direction.NORTH, NEUTRONS, true);
        context.checkEqual(NeutronContainerEntity.CAPACITY + " 700", container.getNeutrons() + " " + next.getNeutrons(), "Neutrons in two containers");
        MachineTests.tick(container, 1);
        context.checkEqual(700, next.getNeutrons(), "Neutrons after the first container had its turn");

        for (int[] example : new int[][]{{0, 0}, {1, 1}, {NeutronContainerEntity.CAPACITY / 2, 8}, {NeutronContainerEntity.CAPACITY, 15}}) {
            container.setNeutrons(example[0]);
            context.checkEqual(example[1], context.comparatorSignal(container.getBlockPos()), "Signal of the comparator with " + example[0]);
        }
        Player player = context.fakePlayer();
        NeutronContainerMenu menu = (NeutronContainerMenu) container.createMenu(1, player.getInventory(), player);
        context.checkEqual(NeutronContainerEntity.CAPACITY, menu.getNeutrons(), "Neutrons on the screen");
        context.checkEqual(NeutronContainerEntity.CAPACITY, ((NeutronContainerEntity) context.reload(container)).getNeutrons(), "Neutrons after the world was saved");
    }

    /** Four full containers in a square pass a beam on to each other. It ends where it began. */
    private static void ring(GameTestContext context) {
        BlockPos pos = context.center();
        CrystalBend bend = (CrystalBend) ReactorBlocks.CRYSTAL_BEND.get();
        NeutronContainerEntity first = container(context, pos.east(), Direction.EAST);
        NeutronContainerEntity second = container(context, pos.north(2).east(), Direction.WEST);
        context.level().setBlockAndUpdate(pos.east(2), bend.between(Direction.WEST, Direction.NORTH));
        context.level().setBlockAndUpdate(pos.east(2).north(), guide(Direction.Axis.Z));
        context.level().setBlockAndUpdate(pos.east(2).north(2), bend.between(Direction.SOUTH, Direction.WEST));
        context.level().setBlockAndUpdate(pos.north(2), bend.between(Direction.EAST, Direction.SOUTH));
        context.level().setBlockAndUpdate(pos.north(), guide(Direction.Axis.Z));
        context.level().setBlockAndUpdate(pos, bend.between(Direction.NORTH, Direction.EAST));
        first.setNeutrons(NeutronContainerEntity.CAPACITY);
        second.setNeutrons(NeutronContainerEntity.CAPACITY);
        context.checkEqual(0, NeutronBeam.send(context.level(), pos.east(2).north(), Direction.NORTH, NEUTRONS, true), "Neutrons that full containers take");
        second.setNeutrons(0);
        context.checkEqual(NEUTRONS, NeutronBeam.send(context.level(), pos.north(), Direction.SOUTH, NEUTRONS, true), "Neutrons that the second container takes");
        context.checkEqual(512, second.getNeutrons(), "Neutrons left after three bends");
    }

    /** Half of the neutrons are gone after ten minutes. Light keeps them ten times as long and nothing for ever. */
    private static void decay(GameTestContext context) {
        BlockPos pos = context.center();
        int amount = 8 * NeutronContainerEntity.DECAYS_PER_ITEM;
        NeutronContainerEntity plain = container(context, pos, Direction.NORTH);
        plain.setNeutrons(amount);
        plain.decay(HALF_LIFE_TICKS);
        context.checkEqual(amount / 2, plain.getNeutrons(), "Neutrons after a half-life");
        context.check(plain.getInventory().getStackInSlot(NeutronContainerEntity.ELECTRON_SLOT).is(MaterialItems.ELECTRON.get())
            && plain.getInventory().getStackInSlot(NeutronContainerEntity.HYDROGEN_SLOT).is(MaterialItems.HYDROGEN.get()), "No electrons and hydrogen");
        context.checkEqual(8, MachineTests.count(MachineTests.items(plain, null)), "Electrons and hydrogen");
        for (int tick = 0; tick < HALF_LIFE_TICKS; tick++) {
            plain.decay(1);
        }
        context.check(Math.abs(plain.getNeutrons() - amount / 4) <= 1, "Neutrons after another half-life, tick by tick: " + plain.getNeutrons());

        NeutronContainerEntity light = container(context, pos, Direction.NORTH, ReactorBlocks.LIGHT_NEUTRON_CONTAINER);
        light.setNeutrons(amount);
        light.decay(HALF_LIFE_TICKS * 10);
        context.checkEqual(amount / 2, light.getNeutrons(), "Neutrons in light after ten half-lives");
        NeutronContainerEntity nothing = container(context, pos, Direction.NORTH, ReactorBlocks.VOID_NEUTRON_CONTAINER);
        nothing.setNeutrons(amount);
        nothing.decay(Integer.MAX_VALUE);
        context.checkEqual(amount, nothing.getNeutrons(), "Neutrons in nothing");
        context.checkEqual(0.0, ContainerGrade.VOID.decay(HALF_LIFE_TICKS), "Decay in nothing");
    }

    /** Neutrons also decay while the container is not loaded. */
    private static void unattended(GameTestContext context) {
        NeutronContainerEntity container = container(context, context.center(), Direction.NORTH);
        container.setNeutrons(NeutronContainerEntity.CAPACITY);
        MachineTests.tick(container, 1);
        NeutronContainerEntity unloaded = (NeutronContainerEntity) context.reload(container);
        int before = unloaded.getNeutrons();
        context.later(20, () -> {
            MachineTests.tick(unloaded, 1);
            int expected = (int) (before * ContainerGrade.PLAIN.decay(20));
            context.check(Math.abs(before - unloaded.getNeutrons() - expected) < expected / 5, before - unloaded.getNeutrons() + " decayed instead of " + expected);
        });
    }
}
