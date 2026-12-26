package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeRecipe;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockRecipe;
import com.tonywww.dustandash.content.machine.ionizer.IonizerRecipe;
import com.tonywww.dustandash.content.machine.milling.MillingMachineRecipe;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** The machines' recipes are all there and reach the players unchanged, and what a recipe shows is what it accepts. */
final class RecipeTests {
    private static final int CRAFTING_RECIPES = 121;

    private RecipeTests() {
    }

    static void register() {
        register(IntegratedBlockRecipe.KIND, 37, recipe -> List.of(recipe.result()));
        register(MillingMachineRecipe.KIND, 37, recipe -> List.of(recipe.result()));
        register(CentrifugeRecipe.KIND, 25, CentrifugeRecipe::results);
        register(IonizerRecipe.KIND, 24, IonizerRecipe::results);
        PlatformGameTests.register("recipe/crafting", 20, RecipeTests::crafting);
        PlatformGameTests.register("recipe/curios", 20, RecipeTests::curios);
    }

    private static void crafting(GameTestContext context) {
        Map<String, String> problems = context.tryCraftingRecipes();
        // The recipe of the guide book is only there together with Patchouli; of those of the unwritten one there is always one.
        int count = problems.size() - (problems.containsKey("dustandash:crafting/guide_book") ? 1 : 0);
        context.checkEqual(CRAFTING_RECIPES, count, "Recipes");
        problems.values().removeIf(String::isEmpty);
        context.checkEqual(Map.of(), problems, "Recipes that cannot be used");
    }

    /** The Ionizer makes every curio, and none of them of a sword. */
    private static void curios(GameTestContext context) {
        for (Supplier<Item> curio : List.of(EquipmentItems.JUDGEMENT, EquipmentItems.LIGHT_FORGED_HALO, EquipmentItems.DARK_FORGED_HALO,
                EquipmentItems.VOID_RING)) {
            List<IonizerRecipe> recipes = IonizerRecipe.KIND.all(context.level()).stream().map(PlatformRecipes.Loaded::recipe)
                .filter(recipe -> recipe.results().stream().anyMatch(result -> result.is(curio.get()))).toList();
            context.checkEqual(1, recipes.size(), "Recipes of " + curio.get());
            for (PlatformIngredient ingredient : recipes.get(0).ingredients()) {
                for (ItemStack stack : ingredient.stacks()) {
                    context.check(!stack.is(ItemTags.SWORDS), curio.get() + " is made of " + stack);
                }
            }
        }
    }

    private static <R extends MachineRecipe> void register(PlatformRecipes.Kind<R> kind, int count, Function<R, List<ItemStack>> results) {
        PlatformGameTests.register("recipe/" + kind.name(), 20, context -> check(context, kind, count, results));
    }

    private static <R extends MachineRecipe> void check(GameTestContext context, PlatformRecipes.Kind<R> kind, int count,
                                                        Function<R, List<ItemStack>> results) {
        List<PlatformRecipes.Loaded<R>> recipes = kind.all(context.level());
        context.checkEqual(count, recipes.size(), "Recipes");
        Set<String> ids = new HashSet<>();
        for (PlatformRecipes.Loaded<R> loaded : recipes) {
            context.check(ids.add(loaded.id()), "Loaded twice: " + loaded.id());
            R recipe = loaded.recipe();
            R received = kind.networkRoundTrip(context.level(), recipe);
            for (int slot = 0; slot < recipe.ingredients().size(); slot++) {
                List<ItemStack> shown = recipe.ingredients().get(slot).stacks();
                context.checkEqual(texts(shown), texts(received.ingredients().get(slot).stacks()), loaded.id() + ", ingredient " + slot);
                for (ItemStack stack : shown) {
                    context.check(!stack.is(Items.BARRIER) && recipe.ingredients().get(slot).test(stack),
                        loaded.id() + " does not accept what it shows as ingredient " + slot + ": " + stack);
                }
            }
            context.checkEqual(recipe.ingredients().size(), received.ingredients().size(), loaded.id() + ", ingredients");
            context.checkEqual(texts(results.apply(recipe)), texts(results.apply(received)), loaded.id() + ", results");
            for (ItemStack result : results.apply(recipe)) {
                // The game shows a barrier for a tag without items.
                context.check(!result.is(Items.BARRIER), loaded.id() + " has a result that does not exist");
            }
        }
    }

    private static List<String> texts(List<ItemStack> stacks) {
        return stacks.stream().map(ItemStack::toString).toList();
    }
}
