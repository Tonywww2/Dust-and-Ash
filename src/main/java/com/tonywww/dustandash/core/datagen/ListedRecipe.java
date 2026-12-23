package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A recipe whose ingredients are a list. */
public abstract class ListedRecipe<B extends ListedRecipe<B>> extends RecipeFile {
    private final JsonArray ingredients = new JsonArray();

    protected ListedRecipe(String type) {
        super(type);
    }

    protected abstract B self();

    public B input(JsonObject ingredient) {
        ingredients.add(ingredient);
        return self();
    }

    public B input(ItemLike item) {
        return input(RecipeJson.item(item));
    }

    public B input(Supplier<? extends ItemLike> item) {
        return input(item.get());
    }

    public B input(TagKey<Item> tag) {
        return input(RecipeJson.tag(tag));
    }

    /** The same item in {@code times} slots. */
    public B input(ItemLike item, int times) {
        for (int i = 0; i < times; i++) {
            input(item);
        }
        return self();
    }

    /** The same item in {@code times} slots. */
    public B input(Supplier<? extends ItemLike> item, int times) {
        return input(item.get(), times);
    }

    protected final void requireInputs(int minimum, int maximum) {
        requireSize("ingredients", ingredients, minimum, maximum);
    }

    protected static void requireSize(String what, JsonArray list, int minimum, int maximum) {
        if (list.size() < minimum || list.size() > maximum) {
            throw new IllegalStateException(list.size() + " " + what + " instead of " + (minimum == maximum ? "" : minimum + " to ") + maximum);
        }
    }

    @Override
    protected void describe(JsonObject json) {
        json.add("ingredients", ingredients);
    }
}
