package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A recipe whose ingredients are drawn as rows of symbols. A space is an empty slot. */
public abstract class PatternRecipe<B extends PatternRecipe<B>> extends RecipeFile {
    private final JsonArray pattern = new JsonArray();
    private final JsonObject key = new JsonObject();

    protected PatternRecipe(String type) {
        super(type);
    }

    protected abstract B self();

    public B pattern(String... rows) {
        for (String row : rows) {
            pattern.add(row);
        }
        return self();
    }

    public B define(char symbol, ItemLike item) {
        key.add(String.valueOf(symbol), RecipeJson.item(item));
        return self();
    }

    public B define(char symbol, Supplier<? extends ItemLike> item) {
        return define(symbol, item.get());
    }

    public B define(char symbol, TagKey<Item> tag) {
        key.add(String.valueOf(symbol), RecipeJson.tag(tag));
        return self();
    }

    /** Checks that the rows are equally wide, no larger than a grid of {@code size} × {@code size}, and that each symbol has a meaning. */
    protected final void requirePattern(int size) {
        int width = pattern.isEmpty() ? 0 : pattern.get(0).getAsString().length();
        if (width < 1 || width > size || pattern.size() > size) {
            throw new IllegalStateException("a pattern of " + width + " × " + pattern.size());
        }
        for (JsonElement row : pattern) {
            String text = row.getAsString();
            if (text.length() != width) {
                throw new IllegalStateException("row \"" + text + "\" is not " + width + " wide");
            }
            for (String symbol : text.split("")) {
                if (!symbol.equals(" ") && !key.has(symbol)) {
                    throw new IllegalStateException("'" + symbol + "' has no meaning");
                }
            }
        }
    }

    protected final boolean isFull(int size) {
        return pattern.size() == size && pattern.get(0).getAsString().length() == size;
    }

    @Override
    protected void describe(JsonObject json) {
        json.add("pattern", pattern);
        json.add("key", key);
    }
}
