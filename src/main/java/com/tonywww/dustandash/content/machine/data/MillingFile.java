package com.tonywww.dustandash.content.machine.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.datagen.PatternRecipe;
import com.tonywww.dustandash.core.datagen.RecipeJson;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A recipe file of the milling machine's second step: a picture of 5 × 5 scraps and a catalyst. */
public final class MillingFile extends PatternRecipe<MillingFile> {
    private static final String TYPE = "dustandash:milling";

    private final String result;
    private final int count;
    private JsonObject catalyst;

    private MillingFile(ItemLike result, int count) {
        super(TYPE);
        this.result = RecipeJson.id(result);
        this.count = count;
    }

    public static MillingFile milling(ItemLike result, int count) {
        return new MillingFile(result, count);
    }

    public static MillingFile milling(ItemLike result) {
        return milling(result, 1);
    }

    public static MillingFile milling(Supplier<? extends ItemLike> result, int count) {
        return milling(result.get(), count);
    }

    public static MillingFile milling(Supplier<? extends ItemLike> result) {
        return milling(result.get(), 1);
    }

    /** The first step, which cuts an item into 25 scraps. */
    public static JsonObject cutting(JsonObject input, Supplier<? extends ItemLike> scrap) {
        JsonArray ingredients = new JsonArray();
        ingredients.add(input);
        JsonObject json = new JsonObject();
        json.addProperty("type", TYPE);
        json.addProperty("step1", true);
        json.add("ingredients", ingredients);
        json.add("output", RecipeJson.stack(RecipeJson.id(scrap.get()), 1));
        return json;
    }

    public MillingFile catalyst(ItemLike item) {
        this.catalyst = RecipeJson.item(item);
        return this;
    }

    public MillingFile catalyst(Supplier<? extends ItemLike> item) {
        return catalyst(item.get());
    }

    public MillingFile catalyst(TagKey<Item> tag) {
        this.catalyst = RecipeJson.tag(tag);
        return this;
    }

    @Override
    protected MillingFile self() {
        return this;
    }

    @Override
    protected void describe(JsonObject json) {
        requirePattern(5);
        if (!isFull(5) || catalyst == null) {
            throw new IllegalStateException("5 × 5 symbols and a catalyst are needed");
        }
        super.describe(json);
        json.getAsJsonObject("key").add("catalyst", catalyst);
        json.addProperty("step1", false);
        json.add("output", RecipeJson.stack(result, count));
    }
}
