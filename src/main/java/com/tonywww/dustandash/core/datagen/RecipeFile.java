package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;

/** A recipe to be written. */
public abstract class RecipeFile {
    private final String type;

    /**
     * @param type {@code namespace:path} of the recipe's type
     */
    protected RecipeFile(String type) {
        this.type = type;
    }

    /** Adds everything but the type. Throws {@link IllegalStateException} if something is missing. */
    protected abstract void describe(JsonObject json);

    public final JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        describe(json);
        return json;
    }

    /** Writes the recipe under {@code dustandash:<path>}. */
    public final void save(PlatformDatagen.Output output, String path) {
        try {
            save(output, path, toJson());
        } catch (IllegalStateException exception) {
            throw new IllegalStateException("Recipe " + path + ": " + exception.getMessage(), exception);
        }
    }

    public static void save(PlatformDatagen.Output output, String path, JsonObject recipe) {
        output.write(PlatformDatagen.Kind.RECIPE, ModInfo.MOD_ID + ":" + path, recipe);
    }
}
