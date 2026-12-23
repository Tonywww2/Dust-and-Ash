package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * How JEI shows the recipes of a machine: on the upper part of the machine's own picture, with the slots at the same places.
 *
 * @param texture   the picture; its upper left {@code width} × {@code height} pixels are the background
 * @param slots     puts a recipe into slots
 * @param overlay   draws what else belongs to a recipe, relative to the corner of the background
 * @param clickArea the part of the machine's screen that opens the recipes
 */
public record RecipeView<R extends MachineRecipe>(PlatformRecipes.Kind<R> kind, Supplier<Block> machine, String texture, int width, int height,
                                                  BiConsumer<R, Slots> slots, BiConsumer<R, Canvas> overlay, ClickArea clickArea) {
    /** Takes the slots of a recipe. Empty ingredients and stacks give empty slots. */
    public interface Slots {
        void input(int x, int y, PlatformIngredient ingredient);

        void input(int x, int y, ItemStack stack);

        void output(int x, int y, ItemStack stack);

        /** One block of a fluid. */
        void input(int x, int y, Fluid fluid);

        /** One block of a fluid. */
        void output(int x, int y, Fluid fluid);
    }

    /** A rectangle on a machine's screen. */
    public record ClickArea(Class<? extends AbstractContainerScreen<?>> screen, int x, int y, int width, int height) {
    }
}
