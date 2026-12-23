package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.content.machine.MachineBlocks;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;

import java.util.List;

/** The machines whose recipes JEI shows. */
public final class RecipeViews {
    private static final String INTEGRATED_TEXTURE = "textures/gui/integrated_block_gui.png";
    private static final String MILLING_TEXTURE = "textures/gui/milling_machine_jei.png";
    private static final int WHITE = 0xFFFFFF;

    public static final RecipeView<IntegratedBlockRecipe> INTEGRATED = new RecipeView<>(
        IntegratedBlockRecipe.KIND, MachineBlocks.INTEGRATED_BLOCK, INTEGRATED_TEXTURE, 176, 85,
        RecipeViews::integratedSlots, RecipeViews::drawFrame, new RecipeView.ClickArea(IntegratedBlockScreen.class, 80, 9, 16, 16));

    private static final RecipeView<MillingMachineRecipe> MILLING = new RecipeView<>(
        MillingMachineRecipe.KIND, MachineBlocks.MILLING_MACHINE, MILLING_TEXTURE, 176, 85,
        RecipeViews::millingSlots, (recipe, canvas) -> canvas.blit(MILLING_TEXTURE, 71, 3, 0, 173, 97, 82),
        new RecipeView.ClickArea(MillingMachineScreen.class, 50, 26, 15, 11));

    private static final RecipeView<CentrifugeRecipe> CENTRIFUGE = new RecipeView<>(
        CentrifugeRecipe.KIND, MachineBlocks.CENTRIFUGE, "textures/gui/centrifuge_gui.png", 176, 85,
        RecipeViews::centrifugeSlots, (recipe, canvas) -> drawTicks(canvas, recipe.tick(), 70),
        new RecipeView.ClickArea(CentrifugeScreen.class, 80, 51, 16, 16));

    private static final RecipeView<IonizerRecipe> IONIZER = new RecipeView<>(
        IonizerRecipe.KIND, MachineBlocks.IONIZER, "textures/gui/ionizer_gui.png", 176, 90,
        RecipeViews::ionizerSlots, RecipeViews::drawIonizerText, new RecipeView.ClickArea(IonizerScreen.class, 73, 28, 32, 11));

    /** In the order of the tabs. */
    public static final List<RecipeView<?>> ALL = List.of(INTEGRATED, MILLING, CENTRIFUGE, IONIZER);

    private RecipeViews() {
    }

    private static void integratedSlots(IntegratedBlockRecipe recipe, RecipeView.Slots slots) {
        int[][] places = {{36, 42}, {124, 42}, {58, 31}, {80, 31}, {102, 31}, {58, 53}, {80, 53}, {102, 53}};
        for (int index = 0; index < places.length; index++) {
            slots.input(places[index][0], places[index][1], recipe.ingredients().get(index));
        }
        slots.output(80, 10, recipe.result());
    }

    /** Lights up the frames the recipe needs. */
    private static void drawFrame(IntegratedBlockRecipe recipe, Canvas canvas) {
        if (recipe.level() > 0) {
            canvas.blit(INTEGRATED_TEXTURE, 54, 27, 176, 0, 9, 9);
            canvas.blit(INTEGRATED_TEXTURE, 113, 27, 179, 0, 9, 9);
            canvas.blit(INTEGRATED_TEXTURE, 54, 64, 176, 3, 9, 9);
            canvas.blit(INTEGRATED_TEXTURE, 113, 64, 179, 3, 9, 9);
        }
        if (recipe.level() > 1) {
            canvas.blit(INTEGRATED_TEXTURE, 61, 27, 188, 0, 54, 46);
        }
        if (recipe.level() > 2) {
            canvas.blit(INTEGRATED_TEXTURE, 32, 33, 0, 168, 112, 34);
        }
    }

    private static void millingSlots(MillingMachineRecipe recipe, RecipeView.Slots slots) {
        for (int cell = 0; cell < MillingMachineRecipe.MAX_SLOTS - 1; cell++) {
            int x = 87 + 16 * (cell % MillingMachineRecipe.MAX_WIDTH);
            int y = 4 + 16 * (cell / MillingMachineRecipe.MAX_WIDTH);
            if (recipe.isStep1()) {
                slots.output(x, y, recipe.result());
            } else {
                slots.input(x, y, recipe.ingredients().get(cell + 1));
            }
        }
        if (recipe.isStep1()) {
            slots.input(28, 10, recipe.ingredients().get(0));
        } else {
            slots.input(28, 38, recipe.ingredients().get(0));
            slots.output(28, 66, recipe.result());
        }
    }

    private static void centrifugeSlots(CentrifugeRecipe recipe, RecipeView.Slots slots) {
        slots.input(80, 6, recipe.ingredients().get(0));
        slots.input(80, 27, recipe.ingredients().get(1));
        int[][] places = {{22, 12}, {42, 30}, {22, 48}, {42, 66}, {138, 12}, {118, 30}, {138, 48}, {118, 66}};
        List<ItemStack> results = recipe.results();
        for (int index = 0; index < places.length; index++) {
            slots.output(places[index][0], places[index][1], results.get(index));
        }
    }

    private static void drawTicks(Canvas canvas, int ticks, int y) {
        canvas.shadowedText(Component.literal(ticks + " ticks"), 65, y, WHITE);
    }

    private static void ionizerSlots(IonizerRecipe recipe, RecipeView.Slots slots) {
        int[][] inputs = {{16, 50}, {6, 70}, {26, 70}, {62, 5}, {98, 5}};
        for (int index = 0; index < inputs.length; index++) {
            slots.input(inputs[index][0], inputs[index][1], recipe.ingredients().get(index));
        }
        if (recipe.powerCost() > 0) {
            slots.input(16, 30, new ItemStack(MaterialItems.ELECTRON.get(), recipe.powerCost()));
        }
        if (recipe.inputBlock() instanceof LiquidBlock) {
            slots.input(60, 44, recipe.inputBlock().defaultBlockState().getFluidState().getType());
        } else if (hasItem(recipe.inputBlock())) {
            slots.input(60, 44, new ItemStack(recipe.inputBlock()));
        }

        int[][] outputs = {{135, 49}, {155, 49}, {135, 69}, {155, 69}};
        List<ItemStack> results = recipe.results();
        for (int index = 0; index < outputs.length; index++) {
            slots.output(outputs[index][0], outputs[index][1], results.get(index));
        }
        if (recipe.outputBlock() instanceof LiquidBlock) {
            slots.output(101, 43, recipe.outputBlock().defaultBlockState().getFluidState().getType());
        } else if (hasItem(recipe.outputBlock())) {
            slots.output(101, 43, new ItemStack(recipe.outputBlock()));
        }
    }

    private static boolean hasItem(Block block) {
        return !new ItemStack(block).isEmpty();
    }

    private static void drawIonizerText(IonizerRecipe recipe, Canvas canvas) {
        drawTicks(canvas, recipe.tick(), 60);
        canvas.shadowedText(Component.translatable("jei.dustandash.ionizer_consume_1"), 47, 70, WHITE);
        canvas.shadowedText(Component.translatable("jei.dustandash.ionizer_consume_2").append(String.valueOf(recipe.costElectrodes())), 47, 80, WHITE);
    }
}
