package com.tonywww.dustandash.content.machine.data;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.datagen.ListedRecipe;
import com.tonywww.dustandash.core.datagen.RecipeJson;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A recipe file of the integrated block: up to eight ingredients, one result. */
public final class IntegrateFile extends ListedRecipe<IntegrateFile> {
    private final String result;
    private final int count;
    private int level;

    private IntegrateFile(String result, int count) {
        super("dustandash:integrate");
        this.result = result;
        this.count = count;
    }

    /** With a result of another mod, which the data run does not know. */
    public static IntegrateFile integrate(String result) {
        return new IntegrateFile(result, 1);
    }

    public static IntegrateFile integrate(ItemLike result, int count) {
        return new IntegrateFile(RecipeJson.id(result), count);
    }

    public static IntegrateFile integrate(ItemLike result) {
        return integrate(result, 1);
    }

    public static IntegrateFile integrate(Supplier<? extends ItemLike> result, int count) {
        return integrate(result.get(), count);
    }

    public static IntegrateFile integrate(Supplier<? extends ItemLike> result) {
        return integrate(result.get(), 1);
    }

    /** The integrated frame that is needed, 0 for none. */
    public IntegrateFile level(int level) {
        this.level = level;
        return this;
    }

    @Override
    protected IntegrateFile self() {
        return this;
    }

    @Override
    protected void describe(JsonObject json) {
        requireInputs(1, 8);
        super.describe(json);
        json.addProperty("level", level);
        json.add("output", RecipeJson.stack(result, count));
    }
}
