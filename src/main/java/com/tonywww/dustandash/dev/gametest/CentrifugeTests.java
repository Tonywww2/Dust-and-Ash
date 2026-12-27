package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineConfig;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeAccelerator;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeEntity;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.function.Supplier;

/** Accelerators next to a centrifuge shorten its work, and nothing is lost when the work is interrupted. */
final class CentrifugeTests {
    private static final List<Supplier<Block>> ACCELERATORS = List.of(MachineBlocks.CENTRIFUGE_ACCELERATOR_1,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_2, MachineBlocks.CENTRIFUGE_ACCELERATOR_3, MachineBlocks.CENTRIFUGE_ACCELERATOR_4);
    /** How long the recipe of crushed seeds and a glass container takes. */
    private static final int DURATION = 200;
    /** The same with each of the accelerators. */
    private static final int[] DURATIONS = {130, 70, 30, 20};
    /** The slot of its only result, base oil. */
    private static final int RESULT = 6;
    /** A centrifuge looks for a recipe every fourth tick. */
    private static final int WORK_CYCLE = 4;

    private CentrifugeTests() {
    }

    static void register() {
        PlatformGameTests.register("centrifuge/accelerator_sides", 20, CentrifugeTests::acceleratorSides);
        for (int index = 0; index < ACCELERATORS.size(); index++) {
            int tier = index;
            PlatformGameTests.register("centrifuge/accelerator_" + (tier + 1), 20, context -> accelerated(context, tier));
        }
        PlatformGameTests.register("centrifuge/reload", 20, CentrifugeTests::reload);
        PlatformGameTests.register("centrifuge/drops", 20, CentrifugeTests::drops);
    }

    private static void acceleratorSides(GameTestContext context) {
        BlockPos pos = context.center();
        CentrifugeEntity centrifuge = MachineTests.place(context, pos, MachineBlocks.CENTRIFUGE, CentrifugeEntity.class);
        context.checkEqual(DURATION, centrifuge.getAcceleratedDuration(DURATION), "Duration without accelerator");
        for (int tier = 0; tier < ACCELERATORS.size(); tier++) {
            for (Direction side : Direction.values()) {
                context.level().setBlockAndUpdate(pos.relative(side), ACCELERATORS.get(tier).get().defaultBlockState());
                context.checkEqual(DURATIONS[tier], centrifuge.getAcceleratedDuration(DURATION), "Tier " + (tier + 1) + " on side " + side);
                context.checkEqual(1, centrifuge.getAcceleratedDuration(1), "The shortest recipe");
                context.level().setBlockAndUpdate(pos.relative(side), Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** The best accelerator counts, and only when the work starts. */
    private static void accelerated(GameTestContext context, int tier) {
        BlockPos pos = context.center();
        CentrifugeEntity centrifuge = placeFilled(context, 1);
        context.level().setBlockAndUpdate(pos.above(), ACCELERATORS.get(tier).get().defaultBlockState());
        context.level().setBlockAndUpdate(pos.below(), MachineBlocks.CENTRIFUGE_ACCELERATOR_1.get().defaultBlockState());
        start(context, centrifuge);
        context.level().setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        context.level().setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        finish(context, centrifuge, 1, DURATIONS[tier], ((CentrifugeAccelerator) ACCELERATORS.get(tier).get()).getDurationPercent());
    }

    /** A centrifuge that is loaded again goes on where it was and has taken one of each only. */
    private static void reload(GameTestContext context) {
        CentrifugeEntity centrifuge = placeFilled(context, 2);
        start(context, centrifuge);
        int elapsed = 100 / progress(context);
        MachineTests.tick(centrifuge, elapsed - 1);
        CentrifugeEntity loaded = (CentrifugeEntity) context.reload(centrifuge);
        finish(context, loaded, elapsed, DURATION, 100);
        for (int slot = 0; slot < 2; slot++) {
            context.checkEqual(1, loaded.invItemStackHandler.getStackInSlot(slot).getCount(), "Items left in slot " + slot);
        }
    }

    /** A centrifuge that is removed while it works drops all that was put in, and no result. */
    private static void drops(GameTestContext context) {
        CentrifugeEntity centrifuge = placeFilled(context, 2);
        start(context, centrifuge);
        context.level().destroyBlock(context.center(), false);
        context.checkEqual(2, MachineTests.dropped(context, MaterialItems.CRUSHED_SEEDS.get()), "Dropped seeds");
        context.checkEqual(2, MachineTests.dropped(context, MaterialItems.GLASS_CONTAINER.get()), "Dropped containers");
        context.checkEqual(0, MachineTests.dropped(context, MaterialItems.BASE_OIL.get()), "Dropped results");
    }

    /** A centrifuge with what {@code count} runs need. */
    private static CentrifugeEntity placeFilled(GameTestContext context, int count) {
        CentrifugeEntity centrifuge = MachineTests.place(context, context.center(), MachineBlocks.CENTRIFUGE, CentrifugeEntity.class);
        centrifuge.invItemStackHandler.setStackInSlot(0, new ItemStack(MaterialItems.CRUSHED_SEEDS.get(), count));
        centrifuge.invItemStackHandler.setStackInSlot(1, new ItemStack(MaterialItems.GLASS_CONTAINER.get(), count));
        return centrifuge;
    }

    private static int progress(GameTestContext context) {
        int progress = MachineConfig.MACHINES.centrifugeProgressPerTick.get();
        context.check(progress > 0, "The configuration has stopped the centrifuge");
        return progress;
    }

    /** Lets time pass until the centrifuge has taken the material. That tick is the first one of its work. */
    private static void start(GameTestContext context, CentrifugeEntity centrifuge) {
        int progress = progress(context);
        int before = centrifuge.invItemStackHandler.getStackInSlot(0).getCount();
        int ticks = 0;
        while (centrifuge.invItemStackHandler.getStackInSlot(0).getCount() == before && ticks < WORK_CYCLE) {
            MachineTests.tick(centrifuge, 1);
            ticks++;
        }
        context.checkEqual(Math.max(1, (WORK_CYCLE + progress - 1) / progress), ticks, "Ticks until the work starts");
    }

    /** Lets time pass until the result is there, and checks that the work took as long as recipe viewers say. */
    private static void finish(GameTestContext context, CentrifugeEntity centrifuge, int elapsed, int duration, int durationPercent) {
        int progress = progress(context);
        while (centrifuge.invItemStackHandler.getStackInSlot(RESULT).isEmpty() && elapsed < 220) {
            MachineTests.tick(centrifuge, 1);
            elapsed++;
        }
        context.checkEqual((duration + progress - 1) / progress, elapsed, "Ticks of work");
        context.checkEqual(elapsed, CentrifugeEntity.workTicks(DURATION, durationPercent), "Ticks of work that recipe viewers show");
        context.check(centrifuge.invItemStackHandler.getStackInSlot(RESULT).is(MaterialItems.BASE_OIL.get()), "Wrong result");
    }
}
