package com.tonywww.dustandash.compat.recipe;

import com.tonywww.dustandash.content.machine.milling.MillingMachineRecipe;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;

import java.util.List;
import java.util.Optional;

/**
 * How a player gets the grid of the milling machine ready for a recipe of the second step.
 *
 * @param cut   the first step that fills the whole grid with the scrap the recipe needs; empty if it needs none
 * @param cells what to do with each cell afterwards, row by row
 */
public record CuttingPlan(Optional<MillingMachineRecipe> cut, List<Cell> cells) {
    public enum Cell {
        /** The scrap stays. */
        KEPT,
        /** The scrap is taken out, and nothing comes in. */
        EMPTIED,
        /** The scrap is taken out, and what the recipe wants comes in. */
        REPLACED
    }

    /** The plan for {@code recipe}, with the first steps among {@code all}. */
    public static CuttingPlan of(MillingMachineRecipe recipe, List<MillingMachineRecipe> all) {
        Optional<MillingMachineRecipe> cut = cuts(recipe, all).stream().findFirst();
        return new CuttingPlan(cut, grid(recipe).stream().map(ingredient -> {
            if (ingredient.isEmpty()) {
                return Cell.EMPTIED;
            }
            return cut.isPresent() && ingredient.test(cut.get().result()) ? Cell.KEPT : Cell.REPLACED;
        }).toList());
    }

    /** Every first step whose scrap {@code recipe} takes. */
    public static List<MillingMachineRecipe> cuts(MillingMachineRecipe recipe, List<MillingMachineRecipe> all) {
        return all.stream().filter(MillingMachineRecipe::isStep1)
            .filter(step -> grid(recipe).stream().anyMatch(ingredient -> !ingredient.isEmpty() && ingredient.test(step.result()))).toList();
    }

    private static List<PlatformIngredient> grid(MillingMachineRecipe recipe) {
        return recipe.ingredients().subList(1, MillingMachineRecipe.MAX_SLOTS);
    }

    public int count(Cell cell) {
        return (int) cells.stream().filter(cell::equals).count();
    }
}
