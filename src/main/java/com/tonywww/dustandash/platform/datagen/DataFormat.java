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
        return withData("forge:nbt", PlatformItems.id(item.asItem()), data, true);
    }

    /** An item with at least this data. */
    public static JsonObject partialData(ItemLike item, String data) {
        return partialData(PlatformItems.id(item.asItem()), data);
    }

    /** An item of another mod with at least this data. */
    public static JsonObject partialData(String item, String data) {
        return withData("forge:partial_nbt", item, data, false);
    }

    private static JsonObject withData(String type, String item, String data, boolean count) {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("type", type);
        ingredient.addProperty("item", item);
        if (count) {
            ingredient.addProperty("count", 1);
        }
        ingredient.addProperty("nbt", data);
        return ingredient;
    }

    /** A recipe that exists only together with another mod. */
    public static JsonObject ifLoaded(String modId, JsonObject recipe) {
        return onlyIf(loaded(modId), recipe);
    }

    /** A recipe that exists only without another mod. */
    public static JsonObject ifMissing(String modId, JsonObject recipe) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "forge:not");
        condition.add("value", loaded(modId));
        return onlyIf(condition, recipe);
    }

    private static JsonObject loaded(String modId) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "forge:mod_loaded");
        condition.addProperty("modid", modId);
        return condition;
    }

    private static JsonObject onlyIf(JsonObject condition, JsonObject recipe) {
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
