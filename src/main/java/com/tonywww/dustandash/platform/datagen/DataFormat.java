package com.tonywww.dustandash.platform.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/** The parts of the {@link PlatformDatagen generated files} that only Forge knows. */
public final class DataFormat {
    private DataFormat() {
    }

    /** An item tag that all mods share. */
    public static TagKey<Item> commonTag(String path) {
        return TagKey.create(Registries.ITEM, PlatformIdentifier.id("forge", path));
    }

    /** A block tag that all mods share. */
    public static TagKey<Block> commonBlockTag(String path) {
        return TagKey.create(Registries.BLOCK, PlatformIdentifier.id("forge", path));
    }

    /** An item with exactly this data. */
    public static JsonObject exactData(ItemLike item, String data) {
        return withData("forge:nbt", item, data, true);
    }

    /** An item with at least this data. */
    public static JsonObject partialData(ItemLike item, String data) {
        return withData("forge:partial_nbt", item, data, false);
    }

    private static JsonObject withData(String type, ItemLike item, String data, boolean count) {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", type);
        ingredient.addProperty("item", PlatformItems.id(item.asItem()));
        if (count) {
            ingredient.addProperty("count", 1);
        }
        ingredient.addProperty("nbt", data);
        return ingredient;
    }

    /** A recipe that exists only together with another mod. */
    public static JsonObject ifLoaded(String modId, JsonObject recipe) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "forge:mod_loaded");
        condition.addProperty("modid", modId);
        JsonArray conditions = new JsonArray();
        conditions.add(condition);

        JsonObject entry = new JsonObject();
        entry.add("conditions", conditions);
        entry.add("recipe", recipe);
        JsonArray recipes = new JsonArray();
        recipes.add(entry);

        JsonObject json = new JsonObject();
        json.addProperty("type", "forge:conditional");
        json.add("recipes", recipes);
        return json;
    }
}
