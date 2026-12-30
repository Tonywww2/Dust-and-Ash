package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.compat.jei.RecipeView.Role;
import com.tonywww.dustandash.compat.jei.RecipeView.Slot;
import com.tonywww.dustandash.compat.recipe.CuttingPlan;
import com.tonywww.dustandash.compat.recipe.CuttingPlan.Cell;
import com.tonywww.dustandash.compat.recipe.MergedResults;
import com.tonywww.dustandash.content.machine.MachineBlocks;
import com.tonywww.dustandash.content.machine.MachineConfig;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeAccelerator;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeEntity;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeRecipe;
import com.tonywww.dustandash.content.machine.centrifuge.client.CentrifugeScreen;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockRecipe;
import com.tonywww.dustandash.content.machine.integrated.client.IntegratedBlockScreen;
import com.tonywww.dustandash.content.machine.ionizer.IonizerRecipe;
import com.tonywww.dustandash.content.machine.ionizer.client.IonizerScreen;
import com.tonywww.dustandash.content.machine.milling.MillingMachineRecipe;
import com.tonywww.dustandash.content.machine.milling.client.MillingMachineScreen;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;

import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/** Every kind of page that JEI shows, and the pages of the machines. */
public final class RecipeViews {
    private static final String INTEGRATED_TEXTURE = "textures/gui/integrated_block_gui.png";
    private static final String CENTRIFUGE_TEXTURE = "textures/gui/centrifuge_gui.png";
    private static final String IONIZER_TEXTURE = "textures/gui/ionizer_gui.png";
    private static final int WIDTH = 176;
    /** How thick the edges of a window are. */
    private static final int EDGE = 4;
    private static final int SLOT_GROUND = 0xFF8B8B8B;

    public static final RecipeView<IntegratedBlockRecipe> INTEGRATED = RecipeView.of(
        IntegratedBlockRecipe.KIND, MachineBlocks.INTEGRATED_BLOCK, WIDTH, 124,
        RecipeViews::integratedSlots, RecipeViews::drawIntegrated, new RecipeView.ClickArea(IntegratedBlockScreen.class, 80, 9, 16, 16));

    private static final RecipeView<Milling> MILLING = new RecipeView<>(
        MillingMachineRecipe.KIND.name(), () -> MachineBlocks.MILLING_MACHINE.get().getName(), MachineBlocks.MILLING_MACHINE, RecipeViews::milling, WIDTH, 88,
        RecipeViews::millingSlots, RecipeViews::drawMilling, new RecipeView.ClickArea(MillingMachineScreen.class, 50, 26, 15, 11));

    private static final RecipeView<CentrifugeRecipe> CENTRIFUGE = RecipeView.of(
        CentrifugeRecipe.KIND, MachineBlocks.CENTRIFUGE, WIDTH, 122,
        RecipeViews::centrifugeSlots, RecipeViews::drawCentrifuge, new RecipeView.ClickArea(CentrifugeScreen.class, 80, 51, 16, 16));

    private static final RecipeView<IonizerRecipe> IONIZER = RecipeView.of(
        IonizerRecipe.KIND, MachineBlocks.IONIZER, WIDTH, 90,
        RecipeViews::ionizerSlots, RecipeViews::drawIonizer, new RecipeView.ClickArea(IonizerScreen.class, 73, 28, 32, 11));

    /** In the order of the tabs. */
    public static final List<RecipeView<?>> ALL = List.of(INTEGRATED, MILLING, CENTRIFUGE, IONIZER, BombardmentView.VIEW);

    private RecipeViews() {
    }

    /** Something that a recipe needs and gives back. */
    private static Component kept() {
        return Component.translatable("jei.dustandash.kept").withStyle(ChatFormatting.GREEN);
    }

    static Component note(String name) {
        return Component.translatable("jei.dustandash." + name).withStyle(ChatFormatting.GRAY);
    }

    /**
     * The ground of a page: a machine's picture down to the row {@code cut}, without {@code skipped} rows below its upper edge,
     * made longer with copies of the row {@code plain}, and the lower edge of its window, which ends above the row {@code end}.
     */
    private static void drawWindow(Canvas canvas, String texture, int skipped, int cut, int plain, int end, int height) {
        canvas.blit(texture, 0, 0, 0, 0, WIDTH, EDGE);
        canvas.blit(texture, 0, EDGE, 0, EDGE + skipped, WIDTH, cut - skipped - EDGE);
        for (int y = cut - skipped; y < height - EDGE; y++) {
            canvas.blit(texture, 0, y, 0, plain, WIDTH, 1);
        }
        canvas.blit(texture, 0, height - EDGE, 0, end - EDGE, WIDTH, EDGE);
    }

    // The integrated block: the slots as in the machine, and below them where the frames and the beacon stand in the world.

    /** How much nearer to the upper edge the slots are than in the machine's screen. */
    private static final int INTEGRATED_UP = 4;
    private static final int[][] INTEGRATED_INPUTS = {{36, 38}, {124, 38}, {58, 27}, {80, 27}, {102, 27}, {58, 49}, {80, 49}, {102, 49}};
    private static final List<Supplier<Block>> FRAMES = List.of(
        MachineBlocks.INTEGRATED_FRAME_1, MachineBlocks.INTEGRATED_FRAME_2, MachineBlocks.INTEGRATED_FRAME_3);
    private static final int FRAMES_OF_A_KIND = 4;
    /** The distance between two kinds of frame, each with a plan and a slot below it. */
    private static final int FRAME_STEP = 26;
    /** Where the integrated block is in the picture of the structure. */
    private static final int STRUCTURE_X = 112;
    private static final int STRUCTURE_Y = 82;
    // How far a step to the east or south, and one up, moves a block in that picture: that is how the game tilts a block's icon.
    private static final float EAST_X = 7.07F;
    private static final float EAST_Y = 3.54F;
    private static final float UP_Y = 8.66F;
    /** How much nearer a step to the east or south is; enough that the game does not mix up the sides of two blocks. */
    private static final float EAST_DEPTH = 6.1F;
    private static final float UP_DEPTH = 5F;

    private static void integratedSlots(IntegratedBlockRecipe recipe, RecipeView.Slots slots) {
        for (int index = 0; index < INTEGRATED_INPUTS.length; index++) {
            slots.add(Role.INPUT, INTEGRATED_INPUTS[index][0], INTEGRATED_INPUTS[index][1], recipe.ingredients().get(index).stacks());
        }
        slots.add(Role.OUTPUT, 80, 6, recipe.result());
        for (int kind = 0; kind < Math.min(recipe.level(), FRAMES.size()); kind++) {
            slots.add(Role.KEPT, 9 + kind * FRAME_STEP, 99, new ItemStack(FRAMES.get(kind).get(), FRAMES_OF_A_KIND)).framed().note(kept());
        }
        slots.add(Role.SHOWN, 149, 99, new ItemStack(Items.BEACON)).framed().note(note("beacon"));
    }

    private static void drawIntegrated(IntegratedBlockRecipe recipe, Canvas canvas) {
        drawWindow(canvas, INTEGRATED_TEXTURE, INTEGRATED_UP, 81, 81, 168, INTEGRATED.height());
        drawFrameLights(recipe.level(), canvas);

        for (int kind = 1; kind <= Math.min(recipe.level(), FRAMES.size()); kind++) {
            drawPlan(kind, canvas, 7 + (kind - 1) * FRAME_STEP, 75);
        }
        drawStructure(recipe.level(), canvas);
        // The beacon doubles the result.
        canvas.text(Component.literal("×2"), 99, 10, Icons.GREEN);
        Icons.left(canvas, 114, 14, 45, Icons.GREEN);
        canvas.fill(157, 15, 159, 96, Icons.GREEN);
        // From the beacon's slot to its place.
        for (int x = 132; x < 148; x += 4) {
            canvas.fill(x, 107, x + 2, 108, Icons.GREY);
        }
    }

    /** Lights up the frames in the machine's picture, as its screen does. */
    private static void drawFrameLights(int level, Canvas canvas) {
        if (level > 0) {
            canvas.blit(INTEGRATED_TEXTURE, 54, 27 - INTEGRATED_UP, 176, 0, 9, 9);
            canvas.blit(INTEGRATED_TEXTURE, 113, 27 - INTEGRATED_UP, 179, 0, 9, 9);
            canvas.blit(INTEGRATED_TEXTURE, 54, 64 - INTEGRATED_UP, 176, 3, 9, 9);
            canvas.blit(INTEGRATED_TEXTURE, 113, 64 - INTEGRATED_UP, 179, 3, 9, 9);
        }
        if (level > 1) {
            canvas.blit(INTEGRATED_TEXTURE, 61, 27 - INTEGRATED_UP, 188, 0, 54, 46);
        }
        if (level > 2) {
            canvas.blit(INTEGRATED_TEXTURE, 32, 33 - INTEGRATED_UP, 0, 168, 112, 34);
        }
    }

    /** The kind of frame at a place next to the integrated block, from 1 on; 0 for none. See {@code IntegratedBlockEntity#getStructureLevel}. */
    private static int frameAt(int east, int south) {
        int far = Math.max(Math.abs(east), Math.abs(south));
        int near = Math.min(Math.abs(east), Math.abs(south));
        if (far == 1) {
            return near == 0 ? 1 : 2;
        }
        return far == 2 && near == 0 ? 3 : 0;
    }

    /** The structure from above with the places of one kind of frame. 21 × 21 pixels. */
    private static void drawPlan(int kind, Canvas canvas, int left, int top) {
        canvas.fill(left, top, left + 21, top + 21, SLOT_GROUND);
        for (int south = -2; south <= 2; south++) {
            for (int east = -2; east <= 2; east++) {
                int there = frameAt(east, south);
                int color = 0xFFD6D6D6;
                if (east == 0 && south == 0) {
                    color = 0xFF35D6C0;
                } else if (there == kind) {
                    color = 0xFF6A1FC0;
                } else if (there > 0 && there < kind) {
                    color = 0xFFA79FB4;
                }
                int x = left + 9 + east * 4;
                int y = top + 9 + south * 4;
                canvas.fill(x, y, x + 3, y + 3, color);
            }
        }
    }

    /** The structure as it stands in the world with the beacon below. What is farther away is drawn first. */
    private static void drawStructure(int level, Canvas canvas) {
        drawBlock(new ItemStack(Items.BEACON), canvas, 0, -2, 0);
        for (int distance = -2; distance <= 2; distance++) {
            for (int east = -2; east <= 2; east++) {
                int south = distance - east;
                int kind = Math.abs(south) > 2 ? 0 : frameAt(east, south);
                if (east == 0 && south == 0) {
                    drawBlock(new ItemStack(MachineBlocks.INTEGRATED_BLOCK.get()), canvas, 0, 0, 0);
                } else if (kind > 0 && kind <= level) {
                    drawBlock(new ItemStack(FRAMES.get(kind - 1).get()), canvas, east, 0, south);
                }
            }
        }
    }

    private static void drawBlock(ItemStack block, Canvas canvas, int east, int up, int south) {
        canvas.item(block, STRUCTURE_X + (east - south) * EAST_X, STRUCTURE_Y + (east + south) * EAST_Y - up * UP_Y,
            (east + south) * EAST_DEPTH + up * UP_DEPTH);
    }

    // The milling machine: how the grid gets ready, from left to right, and below it the last step.

    private static final int GRID_X = 93;
    private static final int GRID_Y = 4;
    private static final int GRID_STEP = 16;
    private static final int GRID_LINE = 0xFF373737;
    private static final int KEPT_GROUND = 0xFFA8A8A8;
    private static final int EMPTY_GROUND = 0xFFE2E2E2;
    private static final int REPLACED_GROUND = 0xFF9FC3EA;
    private static final int SCRAP = 0xFF5C5C5C;
    private static final int TAKE_OUT = 0xFFC8443A;
    private static final int TAKE_OUT_TEXT = 0xFFB02A20;
    private static final int PUT_IN = 0xFF5B9BE0;
    private static final int PUT_IN_TEXT = 0xFF1F5FA8;

    private record Milling(MillingMachineRecipe recipe, CuttingPlan plan) {
    }

    private static List<PlatformRecipes.Loaded<Milling>> milling(Level level) {
        List<PlatformRecipes.Loaded<MillingMachineRecipe>> loaded = MillingMachineRecipe.KIND.all(level);
        List<MillingMachineRecipe> recipes = loaded.stream().map(PlatformRecipes.Loaded::recipe).toList();
        return loaded.stream().map(one -> new PlatformRecipes.Loaded<>(one.id(), new Milling(one.recipe(), CuttingPlan.of(one.recipe(), recipes)))).toList();
    }

    private static int cellX(int cell) {
        return GRID_X + GRID_STEP * (cell % MillingMachineRecipe.MAX_WIDTH);
    }

    private static int cellY(int cell) {
        return GRID_Y + GRID_STEP * (cell / MillingMachineRecipe.MAX_WIDTH);
    }

    private static void millingSlots(Milling milling, RecipeView.Slots slots) {
        MillingMachineRecipe recipe = milling.recipe();
        List<Cell> cells = milling.plan().cells();
        if (recipe.isStep1()) {
            slots.add(Role.INPUT, 6, 6, recipe.ingredients().get(0).stacks()).framed();
            for (int cell = 0; cell < cells.size(); cell++) {
                slots.add(Role.OUTPUT, cellX(cell), cellY(cell), recipe.result());
            }
            return;
        }
        milling.plan().cut().ifPresent(cut -> slots.add(Role.INPUT, 6, 6, cut.ingredients().get(0).stacks()).framed());
        for (int cell = 0; cell < cells.size(); cell++) {
            if (cells.get(cell) != Cell.EMPTIED) {
                slots.add(Role.INPUT, cellX(cell), cellY(cell), recipe.ingredients().get(cell + 1).stacks());
            }
        }
        slots.add(Role.INPUT, 56, 65, recipe.ingredients().get(0).stacks()).framed();
        slots.add(Role.OUTPUT, 12, 65, recipe.result()).framed();
    }

    private static void drawMilling(Milling milling, Canvas canvas) {
        int size = GRID_STEP * MillingMachineRecipe.MAX_WIDTH;
        canvas.fill(GRID_X - 1, GRID_Y - 1, GRID_X + size, GRID_Y + size, GRID_LINE);
        if (milling.recipe().isStep1()) {
            canvas.fill(GRID_X, GRID_Y, GRID_X + size - 1, GRID_Y + size - 1, KEPT_GROUND);
            drawCutting(milling.recipe().result(), canvas);
        } else {
            drawAssembling(milling.plan(), canvas);
        }
    }

    /** The workpiece needs an empty grid and fills all of it. Scrap that has been taken out cannot be put back. */
    private static void drawCutting(ItemStack scrap, Canvas canvas) {
        Icons.right(canvas, 26, 15, 8, Icons.GREY);
        drawSmallGrid(canvas, 37, 4, cell -> EMPTY_GROUND);
        Icons.right(canvas, 62, 15, 26, Icons.GREY);

        canvas.item(scrap, 6, 62);
        Icons.right(canvas, 26, 71, 8, Icons.GREY);
        drawSmallGrid(canvas, 37, 60, cell -> cell == 12 ? EMPTY_GROUND : SCRAP);
        Icons.forbidden(canvas, 64, 65);
    }

    private static void drawAssembling(CuttingPlan plan, Canvas canvas) {
        for (int cell = 0; cell < plan.cells().size(); cell++) {
            int x = cellX(cell);
            int y = cellY(cell);
            Cell change = plan.cells().get(cell);
            canvas.fill(x, y, x + GRID_STEP - 1, y + GRID_STEP - 1, switch (change) {
                case KEPT -> KEPT_GROUND;
                case EMPTIED -> EMPTY_GROUND;
                case REPLACED -> REPLACED_GROUND;
            });
            if (change == Cell.EMPTIED && plan.cut().isPresent()) {
                Icons.cross(canvas, x + 5, y + 5, TAKE_OUT);
            }
        }
        if (plan.cut().isPresent()) {
            drawPreparation(plan, canvas);
        }
        Icons.plus(canvas, 79, 69, Icons.GREY);
        Icons.left(canvas, 33, 73, 18, Icons.GREY);
    }

    /** A full grid, the cells to take the scrap from, how many these are, and how many of them get something else. */
    private static void drawPreparation(CuttingPlan plan, Canvas canvas) {
        Icons.right(canvas, 25, 15, 7, Icons.GREY);
        drawSmallGrid(canvas, 34, 4, cell -> SCRAP);
        Icons.right(canvas, 56, 15, 6, Icons.GREY);
        drawSmallGrid(canvas, 64, 4, cell -> plan.cells().get(cell) == Cell.KEPT ? SCRAP : TAKE_OUT);
        Icons.right(canvas, 86, 15, 6, Icons.GREY);

        int replaced = plan.count(Cell.REPLACED);
        canvas.fill(66, 29, 73, 36, SCRAP);
        Icons.down(canvas, 70, 37, 7, TAKE_OUT);
        canvas.text(Component.literal(String.valueOf(plan.count(Cell.EMPTIED) + replaced)), 76, 31, TAKE_OUT_TEXT);
        if (replaced > 0) {
            canvas.fill(66, 48, 73, 55, PUT_IN);
            Icons.right(canvas, 76, 51, 14, PUT_IN);
            canvas.text(Component.literal(String.valueOf(replaced)), 78, 55, PUT_IN_TEXT);
        }
    }

    /** 21 × 21 pixels. */
    private static void drawSmallGrid(Canvas canvas, int left, int top, IntUnaryOperator colors) {
        canvas.fill(left, top, left + 21, top + 21, GRID_LINE);
        for (int cell = 0; cell < MillingMachineRecipe.MAX_SLOTS - 1; cell++) {
            int x = left + 1 + cell % MillingMachineRecipe.MAX_WIDTH * 4;
            int y = top + 1 + cell / MillingMachineRecipe.MAX_WIDTH * 4;
            canvas.fill(x, y, x + 3, y + 3, colors.applyAsInt(cell));
        }
    }

    // The centrifuge: the machine's picture, and below it the accelerators with the time that each of them leaves.

    /** From the middle outwards, so that few results stand next to the machine. */
    private static final int[][] CENTRIFUGE_OUTPUTS = {{42, 30}, {118, 30}, {22, 12}, {138, 12}, {22, 48}, {138, 48}, {42, 66}, {118, 66}};
    private static final List<Supplier<Block>> ACCELERATORS = List.of(MachineBlocks.CENTRIFUGE_ACCELERATOR_1,
        MachineBlocks.CENTRIFUGE_ACCELERATOR_2, MachineBlocks.CENTRIFUGE_ACCELERATOR_3, MachineBlocks.CENTRIFUGE_ACCELERATOR_4);
    private static final int ACCELERATOR_X = 32;
    private static final int ACCELERATOR_STEP = 36;

    private static void centrifugeSlots(CentrifugeRecipe recipe, RecipeView.Slots slots) {
        slots.add(Role.INPUT, 80, 6, recipe.ingredients().get(0).stacks());
        if (!recipe.ingredients().get(1).isEmpty()) {
            slots.add(Role.INPUT, 80, 27, recipe.ingredients().get(1).stacks());
        }
        results(slots, CENTRIFUGE_OUTPUTS, recipe.results());
        for (int index = 0; index < ACCELERATORS.size(); index++) {
            slots.add(Role.SHOWN, ACCELERATOR_X + index * ACCELERATOR_STEP, 89, new ItemStack(ACCELERATORS.get(index).get()))
                .framed().note(note("accelerator"));
        }
    }

    private static void results(RecipeView.Slots slots, int[][] places, List<ItemStack> results) {
        List<ItemStack> merged = MergedResults.of(results);
        for (int index = 0; index < merged.size(); index++) {
            slots.add(Role.OUTPUT, places[index][0], places[index][1], merged.get(index));
        }
    }

    private static void drawCentrifuge(CentrifugeRecipe recipe, Canvas canvas) {
        drawWindow(canvas, CENTRIFUGE_TEXTURE, 0, 85, 88, 172, CENTRIFUGE.height());
        if (recipe.ingredients().get(1).isEmpty()) {
            canvas.fill(80, 27, 96, 43, SLOT_GROUND);
            Icons.forbidden(canvas, 83, 30);
        }
        Icons.time(canvas, CentrifugeEntity.workTicks(recipe.tick(), 100), 88, 70);
        Icons.clock(canvas, 10, 94);
        for (int index = 0; index < ACCELERATORS.size(); index++) {
            if (ACCELERATORS.get(index).get() instanceof CentrifugeAccelerator accelerator) {
                String seconds = Icons.seconds(CentrifugeEntity.workTicks(recipe.tick(), accelerator.getDurationPercent()));
                Icons.centered(canvas, Component.literal(seconds), ACCELERATOR_X + 8 + index * ACCELERATOR_STEP, 109, Icons.INK);
            }
        }
    }

    // The ionizer: the machine's picture, with the machine on top of the block it works on, before and after.

    private static final int[][] IONIZER_INPUTS = {{16, 50}, {6, 70}, {26, 70}};
    private static final int[][] ELECTRODES = {{62, 5}, {98, 5}};
    private static final int[][] IONIZER_OUTPUTS = {{135, 51}, {153, 51}, {135, 69}, {153, 69}};
    private static final int BLOCK_BEFORE_X = 56;
    private static final int BLOCK_AFTER_X = 104;
    private static final int BLOCK_Y = 69;

    private static void ionizerSlots(IonizerRecipe recipe, RecipeView.Slots slots) {
        for (int index = 0; index < IONIZER_INPUTS.length; index++) {
            slots.add(Role.INPUT, IONIZER_INPUTS[index][0], IONIZER_INPUTS[index][1], recipe.ingredients().get(index).stacks());
        }
        for (int index = 0; index < ELECTRODES.length; index++) {
            List<ItemStack> electrode = recipe.ingredients().get(IONIZER_INPUTS.length + index).stacks();
            Slot slot = slots.add(recipe.costElectrodes() ? Role.INPUT : Role.KEPT, ELECTRODES[index][0], ELECTRODES[index][1], electrode);
            if (!recipe.costElectrodes()) {
                slot.note(kept());
            }
        }
        if (recipe.powerCost() > 0) {
            slots.add(Role.INPUT, 16, 30, new ItemStack(MaterialItems.ELECTRON.get(), recipe.powerCost()));
        }
        block(slots, Role.INPUT, BLOCK_BEFORE_X, recipe.inputBlock());
        block(slots, Role.OUTPUT, BLOCK_AFTER_X, recipe.outputBlock());
        results(slots, IONIZER_OUTPUTS, recipe.results());
    }

    /** A block in the world. Air has no slot. */
    private static void block(RecipeView.Slots slots, Role role, int x, Block block) {
        ItemStack stack = new ItemStack(block);
        if (block instanceof LiquidBlock) {
            slots.add(role, x, BLOCK_Y, block.defaultBlockState().getFluidState().getType()).framed().note(note("source"));
        } else if (!stack.isEmpty()) {
            slots.add(role, x, BLOCK_Y, stack).framed();
        }
    }

    private static void drawIonizer(IonizerRecipe recipe, Canvas canvas) {
        drawWindow(canvas, IONIZER_TEXTURE, 0, 86, 86, 172, IONIZER.height());
        Icons.time(canvas, (int) Math.ceil(recipe.tick() / MachineConfig.MACHINES.ionizerProgressPerTick.get()), 88, 40);
        ItemStack machine = new ItemStack(MachineBlocks.IONIZER.get());
        canvas.item(machine, BLOCK_BEFORE_X, BLOCK_Y - 17);
        canvas.item(machine, BLOCK_AFTER_X, BLOCK_Y - 17);
        Icons.right(canvas, 78, 77, 20, Icons.GREY);
        if (recipe.outputBlock().defaultBlockState().isAir()) {
            Icons.gone(canvas, BLOCK_AFTER_X, BLOCK_Y, Icons.GREY);
        }
        if (!recipe.costElectrodes()) {
            Icons.loop(canvas, 50, 9);
            Icons.loop(canvas, 118, 9);
        }
        // The results drop out of the machine.
        Icons.down(canvas, 152, 37, 11, Icons.GREY);
    }
}
