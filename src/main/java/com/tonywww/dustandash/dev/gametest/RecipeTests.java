package com.tonywww.dustandash.dev.gametest;

import com.tonywww.dustandash.compat.recipe.CuttingPlan;
import com.tonywww.dustandash.compat.recipe.MergedResults;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeRecipe;
import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockRecipe;
import com.tonywww.dustandash.content.machine.ionizer.IonizerRecipe;
import com.tonywww.dustandash.content.machine.milling.MillingMachineRecipe;
import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.chamber.Aim;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberEntity;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberMenu;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentRecipe;
import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.dev.GameTestContext;
import com.tonywww.dustandash.platform.dev.PlatformGameTests;
import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The machines' recipes are all there and reach the players unchanged, what a recipe shows is what it accepts, and what recipe
 * viewers work out from the recipes is right.
 */
final class RecipeTests {
    private static final int CRAFTING_RECIPES = 129;
    // The slots of the milling machine: workpiece, catalyst, result and grid.
    private static final int MILLING_CATALYST = 1;
    private static final int MILLING_GRID = 3;
    private static final int MILLING_CELLS = 25;

    private RecipeTests() {
    }

    static void register() {
        register(IntegratedBlockRecipe.KIND, 58, recipe -> List.of(recipe.result()));
        register(MillingMachineRecipe.KIND, 40, recipe -> List.of(recipe.result()));
        register(CentrifugeRecipe.KIND, 25, CentrifugeRecipe::results);
        register(IonizerRecipe.KIND, 24, IonizerRecipe::results);
        register(BombardmentRecipe.KIND, 20, recipe -> recipe.steps().stream().flatMap(step -> step.results().stream()).toList());
        PlatformGameTests.register("recipe/crafting", 20, RecipeTests::crafting);
        PlatformGameTests.register("recipe/curios", 20, RecipeTests::curios);
        PlatformGameTests.register("recipe/cutting_plan", 20, RecipeTests::cuttingPlan);
        PlatformGameTests.register("recipe/merged_results", 20, RecipeTests::mergedResults);
        PlatformGameTests.register("recipe/neutron_items", 20, RecipeTests::neutronItems);
        PlatformGameTests.register("recipe/doses", 20, RecipeTests::doses);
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

    /** A player who does what the page of a recipe says ends up with a grid that the milling machine accepts. */
    private static void cuttingPlan(GameTestContext context) {
        List<PlatformRecipes.Loaded<MillingMachineRecipe>> loaded = MillingMachineRecipe.KIND.all(context.level());
        List<MillingMachineRecipe> recipes = loaded.stream().map(PlatformRecipes.Loaded::recipe).toList();
        Set<String> withoutScrap = new TreeSet<>();
        for (PlatformRecipes.Loaded<MillingMachineRecipe> one : loaded) {
            MillingMachineRecipe recipe = one.recipe();
            if (recipe.isStep1()) {
                continue;
            }
            CuttingPlan plan = CuttingPlan.of(recipe, recipes);
            int cuts = CuttingPlan.cuts(recipe, recipes).size();
            context.check(cuts <= 1, one.id() + " takes the scrap of " + cuts + " workpieces, but the grid can only be filled with one");
            if (cuts == 0) {
                withoutScrap.add(one.id());
            }
            context.checkEqual(MILLING_CELLS, plan.count(CuttingPlan.Cell.KEPT) + plan.count(CuttingPlan.Cell.EMPTIED)
                + plan.count(CuttingPlan.Cell.REPLACED), one.id() + ", cells");

            SimpleContainer slots = new SimpleContainer(MILLING_GRID + MILLING_CELLS);
            slots.setItem(MILLING_CATALYST, shown(recipe, 0));
            for (int cell = 0; cell < MILLING_CELLS; cell++) {
                slots.setItem(MILLING_GRID + cell, switch (plan.cells().get(cell)) {
                    case KEPT -> plan.cut().orElseThrow().result();
                    case EMPTIED -> ItemStack.EMPTY;
                    case REPLACED -> shown(recipe, cell + 1);
                });
            }
            context.check(recipe.matches(slots), one.id() + " does not accept what its plan makes");
        }
        context.checkEqual(Set.of("dustandash:milling/glass_container"), withoutScrap, "Recipes without scrap");
    }

    private static ItemStack shown(MillingMachineRecipe recipe, int ingredient) {
        return recipe.ingredients().get(ingredient).stacks().get(0);
    }

    /** Merging loses nothing and leaves each item in one place only. */
    private static void mergedResults(GameTestContext context) {
        Stream.concat(
            CentrifugeRecipe.KIND.all(context.level()).stream().map(one -> new PlatformRecipes.Loaded<>(one.id(), one.recipe().results())),
            IonizerRecipe.KIND.all(context.level()).stream().map(one -> new PlatformRecipes.Loaded<>(one.id(), one.recipe().results()))
        ).forEach(one -> {
            List<ItemStack> merged = MergedResults.of(one.recipe());
            context.checkEqual(amounts(one.recipe()), amounts(merged), one.id() + ", amounts");
            context.checkEqual(amounts(merged).size(), merged.size(), one.id() + ", places");
        });
    }

    private static Map<Item, Integer> amounts(List<ItemStack> stacks) {
        return stacks.stream().filter(stack -> !stack.isEmpty()).collect(Collectors.toMap(ItemStack::getItem, ItemStack::getCount, Integer::sum));
    }

    /** The chamber has a use for every item that older versions could fill with neutrons. */
    private static void neutronItems(GameTestContext context) {
        List<PlatformIngredient> used = BombardmentRecipe.KIND.all(context.level()).stream().flatMap(loaded -> loaded.recipe().ingredients().stream()).toList();
        int count = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (stack.is(ModTags.Items.NEUTRON_CONTAINER)) {
                count++;
                context.check(used.stream().anyMatch(ingredient -> ingredient.test(stack)), "No use for " + item);
            }
        }
        context.check(count > 0, "No items that older versions could fill");
    }

    /** With the same contents every dose leads to one recipe, the chamber can be set to it, and there is a button for each product. */
    private static void doses(GameTestContext context) {
        List<PlatformRecipes.Loaded<BombardmentRecipe>> recipes = BombardmentRecipe.KIND.all(context.level());
        for (PlatformRecipes.Loaded<BombardmentRecipe> loaded : recipes) {
            BombardmentRecipe recipe = loaded.recipe();
            List<ItemStack> additions = recipe.additions().stream().map(part -> part.ingredient().stacks().get(0)).toList();
            for (ItemStack material : recipe.material().ingredient().stacks()) {
                List<Aim> aims = Aim.find(context.level(), material, additions);
                List<Integer> doses = aims.stream().map(aim -> aim.step().dose()).toList();
                context.checkEqual(new TreeSet<>(doses).size(), doses.size(), loaded.id() + ", doses for " + material + " " + doses);
                context.check(doses.get(doses.size() - 1) <= BombardmentChamberEntity.MAX_DIAL, loaded.id() + " needs more than the largest dose");
                context.check(BombardmentChamberMenu.FIRST_AIM + aims.size() <= Byte.MAX_VALUE, loaded.id() + " has more products than buttons");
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
