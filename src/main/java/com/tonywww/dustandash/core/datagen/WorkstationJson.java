package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonObject;

/** Recipes of the furnaces, the stonecutter and the smithing table as JSON. */
public final class WorkstationJson {
    private WorkstationJson() {
    }

    /**
     * @param station {@code smelting} or {@code blasting}
     * @param ticks   how long it takes
     */
    public static JsonObject cooking(String station, JsonObject input, String result, float experience, int ticks) {
        JsonObject json = cooking(station, input, experience, ticks);
        json.addProperty("category", "misc");
        json.addProperty("result", result);
        return json;
    }

    /** With a number of results, which vanilla's own format cannot tell. */
    public static JsonObject cooking(String station, JsonObject input, String result, int count, float experience, int ticks) {
        JsonObject json = cooking(station, input, experience, ticks);
        json.add("result", RecipeJson.stack(result, count));
        return json;
    }

    private static JsonObject cooking(String station, JsonObject input, float experience, int ticks) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:" + station);
        json.add("ingredient", input);
        json.addProperty("experience", experience);
        json.addProperty("cookingtime", ticks);
        return json;
    }

    public static JsonObject stonecutting(JsonObject input, String result, int count) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:stonecutting");
        json.add("ingredient", input);
        json.addProperty("result", result);
        json.addProperty("count", count);
        return json;
    }

    public static JsonObject smithing(JsonObject template, JsonObject base, JsonObject addition, String result) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:smithing_transform");
        json.add("template", template);
        json.add("base", base);
        json.add("addition", addition);
        json.add("result", RecipeJson.item(result));
        return json;
    }
}
