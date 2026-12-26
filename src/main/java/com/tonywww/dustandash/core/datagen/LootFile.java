package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** A loot table. */
public final class LootFile {
    private final String type;
    private final JsonArray pools = new JsonArray();
    /** Those of the last pool. */
    private JsonArray entries;

    /**
     * @param type  what uses the table, for example {@code minecraft:block}
     * @param rolls how many entries are drawn from the first pool
     */
    public LootFile(String type, float rolls) {
        this.type = type;
        pool(rolls);
    }

    /** Whatever follows is in a pool of its own, from which {@code rolls} entries are drawn. */
    public LootFile pool(float rolls) {
        entries = new JsonArray();
        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", rolls);
        pool.addProperty("bonus_rolls", 0F);
        pool.add("entries", entries);
        pools.add(pool);
        return this;
    }

    public LootFile item(Supplier<? extends ItemLike> item, int weight) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", RecipeJson.id(item.get()));
        return add(entry, weight);
    }

    public LootFile nothing(int weight) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:empty");
        return add(entry, weight);
    }

    private LootFile add(JsonObject entry, int weight) {
        if (weight != 1) {
            entry.addProperty("weight", weight);
        }
        entries.add(entry);
        return this;
    }

    /** Writes the table under {@code dustandash:<path>}. */
    public void save(PlatformDatagen.Output output, String path) {
        String id = ModInfo.MOD_ID + ":" + path;
        JsonObject json = new JsonObject();
        json.addProperty("type", type);
        json.add("pools", pools);
        json.addProperty("random_sequence", id);
        output.write(PlatformDatagen.Kind.LOOT_TABLE, id, json);
    }
}
