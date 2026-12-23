package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonObject;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** Recipes of the crafting table. */
public final class CraftingRecipes {
    private CraftingRecipes() {
    }

    public static Shaped shaped(ItemLike result, int count) {
        return new Shaped(result, count);
    }

    public static Shaped shaped(ItemLike result) {
        return shaped(result, 1);
    }

    public static Shaped shaped(Supplier<? extends ItemLike> result, int count) {
        return shaped(result.get(), count);
    }

    public static Shaped shaped(Supplier<? extends ItemLike> result) {
        return shaped(result.get(), 1);
    }

    public static Shapeless shapeless(ItemLike result, int count) {
        return new Shapeless(result, count);
    }

    public static Shapeless shapeless(ItemLike result) {
        return shapeless(result, 1);
    }

    public static Shapeless shapeless(Supplier<? extends ItemLike> result, int count) {
        return shapeless(result.get(), count);
    }

    public static Shapeless shapeless(Supplier<? extends ItemLike> result) {
        return shapeless(result.get(), 1);
    }

    private static void addResult(JsonObject json, ItemLike result, int count) {
        String id = RecipeJson.id(result);
        json.addProperty("category", "misc");
        json.add("result", count == 1 ? RecipeJson.item(id) : RecipeJson.stack(id, count));
    }

    public static final class Shaped extends PatternRecipe<Shaped> {
        private final ItemLike result;
        private final int count;

        private Shaped(ItemLike result, int count) {
            super("minecraft:crafting_shaped");
            this.result = result;
            this.count = count;
        }

        @Override
        protected Shaped self() {
            return this;
        }

        @Override
        protected void describe(JsonObject json) {
            requirePattern(3);
            super.describe(json);
            addResult(json, result, count);
            json.addProperty("show_notification", true);
        }
    }

    public static final class Shapeless extends ListedRecipe<Shapeless> {
        private final ItemLike result;
        private final int count;

        private Shapeless(ItemLike result, int count) {
            super("minecraft:crafting_shapeless");
            this.result = result;
            this.count = count;
        }

        @Override
        protected Shapeless self() {
            return this;
        }

        @Override
        protected void describe(JsonObject json) {
            requireInputs(1, 9);
            super.describe(json);
            addResult(json, result, count);
        }
    }
}
