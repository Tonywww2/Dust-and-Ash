package com.tonywww.dustandash.content.reactor.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.datagen.RecipeFile;
import com.tonywww.dustandash.core.datagen.RecipeJson;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A recipe file of the bombardment chamber: a material, what is added to it, and what it becomes at which dose. */
public final class BombardmentFile extends RecipeFile {
    private final JsonObject material;
    private final JsonArray additions = new JsonArray();
    private final JsonArray steps = new JsonArray();
    private JsonArray outputs;

    private BombardmentFile(JsonObject material) {
        super("dustandash:bombardment");
        this.material = material;
    }

    public static BombardmentFile bombard(ItemLike material, int count) {
        return new BombardmentFile(part(RecipeJson.item(material), count));
    }

    public static BombardmentFile bombard(ItemLike material) {
        return bombard(material, 1);
    }

    public static BombardmentFile bombard(Supplier<? extends ItemLike> material) {
        return bombard(material.get());
    }

    public static BombardmentFile bombard(TagKey<Item> material) {
        return new BombardmentFile(part(RecipeJson.tag(material), 1));
    }

    private static JsonObject part(JsonObject ingredient, int count) {
        JsonObject json = new JsonObject();
        json.add("ingredient", ingredient);
        json.addProperty("count", count);
        return json;
    }

    public BombardmentFile with(ItemLike addition, int count) {
        additions.add(part(RecipeJson.item(addition), count));
        return this;
    }

    public BombardmentFile with(Supplier<? extends ItemLike> addition, int count) {
        return with(addition.get(), count);
    }

    /** Begins a step; its outputs follow. {@code dose} counts for each item of the material. */
    public BombardmentFile at(int dose) {
        outputs = new JsonArray();
        JsonObject step = new JsonObject();
        step.addProperty("dose", dose);
        step.add("outputs", outputs);
        steps.add(step);
        return this;
    }

    public BombardmentFile gives(ItemLike output, int count) {
        outputs.add(RecipeJson.stack(RecipeJson.id(output), count));
        return this;
    }

    public BombardmentFile gives(ItemLike output) {
        return gives(output, 1);
    }

    public BombardmentFile gives(Supplier<? extends ItemLike> output, int count) {
        return gives(output.get(), count);
    }

    public BombardmentFile gives(Supplier<? extends ItemLike> output) {
        return gives(output, 1);
    }

    @Override
    protected void describe(JsonObject json) {
        if (steps.isEmpty() || outputs.isEmpty()) {
            throw new IllegalStateException("A step without an output");
        }
        json.add("material", material);
        json.add("additions", additions);
        json.add("steps", steps);
    }
}
