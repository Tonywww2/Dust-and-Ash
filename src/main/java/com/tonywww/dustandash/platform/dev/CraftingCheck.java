package com.tonywww.dustandash.platform.dev;

import com.tonywww.dustandash.core.ModInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
//? if forge {
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
//?} else {
/*import net.minecraft.world.item.crafting.CraftingInput;
*///?}
//? if >=26.1 {
/*import net.minecraft.world.item.crafting.display.SlotDisplayContext;
*///?}

/** Lays the items that a crafting recipe shows into a crafting table and asks the recipe about them. */
final class CraftingCheck {
    private static final int SIDE = 3;

    private CraftingCheck() {
    }

    /** What is wrong with each of the mod's crafting recipes; an empty text if nothing is. The key is the recipe's id. */
    static Map<String, String> run(ServerLevel level) {
        Map<String, String> results = new TreeMap<>();
        //? if forge {
        for (CraftingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (recipe.getId().getNamespace().equals(ModInfo.MOD_ID)) {
                results.put(recipe.getId().toString(), check(recipe, level));
            }
        }
        //?}
        //? if neoforge && <26.1 {
        /*for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (holder.id().getNamespace().equals(ModInfo.MOD_ID)) {
                results.put(holder.id().toString(), check(holder.value(), level));
            }
        }
        *///?}
        //? if >=26.1 {
        /*for (var holder : level.recipeAccess().recipeMap().byType(RecipeType.CRAFTING)) {
            if (holder.id().identifier().getNamespace().equals(ModInfo.MOD_ID)) {
                results.put(holder.id().identifier().toString(), check(holder.value(), level));
            }
        }
        *///?}
        return results;
    }

    private static String check(CraftingRecipe recipe, ServerLevel level) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(SIDE * SIDE, ItemStack.EMPTY));
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : SIDE;
        List<ItemStack> shown = shown(recipe, level);
        for (int i = 0; i < shown.size(); i++) {
            // The game shows a barrier for a tag without items.
            if (shown.get(i) != null && (shown.get(i).isEmpty() || shown.get(i).is(Items.BARRIER))) {
                return "nothing fits ingredient " + i;
            }
            grid.set(i / width * SIDE + i % width, shown.get(i) == null ? ItemStack.EMPTY : shown.get(i).copy());
        }
        return matches(recipe, grid, level) ? "" : "does not accept " + grid;
    }

    /** The first item that each ingredient shows; {@code null} for a place that stays empty. */
    private static List<ItemStack> shown(CraftingRecipe recipe, ServerLevel level) {
        List<ItemStack> shown = new ArrayList<>();
        //? if <26.1 {
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                shown.add(null);
            } else {
                shown.add(ingredient.getItems().length == 0 ? ItemStack.EMPTY : ingredient.getItems()[0]);
            }
        }
        //?} else {
        /*if (recipe instanceof ShapedRecipe shaped) {
            shaped.getIngredients().forEach(ingredient -> shown.add(ingredient.map(present -> first(present, level)).orElse(null)));
        } else {
            recipe.placementInfo().ingredients().forEach(ingredient -> shown.add(first(ingredient, level)));
        }
        *///?}
        return shown;
    }

    //? if >=26.1 {
    /*private static ItemStack first(Ingredient ingredient, ServerLevel level) {
        return ingredient.display().resolveForFirstStack(SlotDisplayContext.fromLevel(level));
    }
    *///?}

    private static boolean matches(CraftingRecipe recipe, List<ItemStack> grid, ServerLevel level) {
        //? if forge {
        return recipe.matches(table(grid), level);
        //?} else {
        /*return recipe.matches(CraftingInput.of(SIDE, SIDE, grid), level);
        *///?}
    }

    /** What a crafting table makes of {@code items}, one in each place; empty if no recipe takes them. */
    static ItemStack craft(List<ItemStack> items, ServerLevel level) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(SIDE * SIDE, ItemStack.EMPTY));
        for (int slot = 0; slot < items.size(); slot++) {
            grid.set(slot, items.get(slot).copy());
        }
        //? if forge {
        TransientCraftingContainer table = table(grid);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, table, level)
            .map(recipe -> recipe.assemble(table, level.registryAccess())).orElse(ItemStack.EMPTY);
        //?}
        //? if neoforge && <26.1 {
        /*CraftingInput table = CraftingInput.of(SIDE, SIDE, grid);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, table, level)
            .map(holder -> holder.value().assemble(table, level.registryAccess())).orElse(ItemStack.EMPTY);
        *///?}
        //? if >=26.1 {
        /*CraftingInput table = CraftingInput.of(SIDE, SIDE, grid);
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, table, level)
            .map(holder -> holder.value().assemble(table)).orElse(ItemStack.EMPTY);
        *///?}
    }

    //? if forge {
    private static TransientCraftingContainer table(List<ItemStack> grid) {
        TransientCraftingContainer container = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, SIDE, SIDE);
        for (int slot = 0; slot < grid.size(); slot++) {
            container.setItem(slot, grid.get(slot));
        }
        return container;
    }
    //?}
}
