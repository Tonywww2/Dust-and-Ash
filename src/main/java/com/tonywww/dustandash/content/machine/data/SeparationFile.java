package com.tonywww.dustandash.content.machine.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.datagen.ListedRecipe;
import com.tonywww.dustandash.core.datagen.RecipeJson;
import com.tonywww.dustandash.core.registry.CoreItems;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A recipe file of a machine that turns ingredients into a fixed number of outputs, some of which may be empty. */
public abstract class SeparationFile<B extends SeparationFile<B>> extends ListedRecipe<B> {
    private final int inputCount;
    private final int outputCount;
    private final JsonArray outputs = new JsonArray();

    protected SeparationFile(String type, int inputCount, int outputCount) {
        super(type);
        this.inputCount = inputCount;
        this.outputCount = outputCount;
    }

    public B output(ItemLike item) {
        outputs.add(RecipeJson.item(item));
        return self();
    }

    public B output(Supplier<? extends ItemLike> item) {
        return output(item.get());
    }

    /** The same item in {@code times} slots. */
    public B output(Supplier<? extends ItemLike> item, int times) {
        for (int i = 0; i < times; i++) {
            output(item);
        }
        return self();
    }

    /** The same item in {@code times} slots. */
    public B output(ItemLike item, int times) {
        return output(() -> item, times);
    }

    /** The first item of the tag. */
    public B output(TagKey<Item> tag) {
        outputs.add(RecipeJson.tag(tag));
        return self();
    }

    /** Leaves {@code times} output slots empty. */
    public B empty(int times) {
        return output(CoreItems.EMPTY, times);
    }

    @Override
    protected void describe(JsonObject json) {
        requireInputs(inputCount, inputCount);
        requireSize("outputs", outputs, outputCount, outputCount);
        super.describe(json);
        json.add("outputs", outputs);
    }
}
