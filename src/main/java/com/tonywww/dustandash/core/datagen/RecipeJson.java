package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

/** Ingredients and results of recipes as JSON. */
public final class RecipeJson {
    private RecipeJson() {
    }

    public static JsonObject item(ItemLike item) {
        return item(id(item));
    }

    public static JsonObject item(Supplier<? extends ItemLike> item) {
        return item(item.get());
    }

    /** An item of another mod, which the data run does not know. */
    public static JsonObject item(String id) {
        JsonObject json = new JsonObject();
        json.addProperty("item", id);
        return json;
    }

    public static JsonObject tag(TagKey<Item> tag) {
        JsonObject json = new JsonObject();
        json.addProperty("tag", tag.location().toString());
        return json;
    }

    public static JsonObject stack(String id, int count) {
        JsonObject json = item(id);
        json.addProperty("count", count);
        return json;
    }

    public static String id(ItemLike item) {
        if (item.asItem() == Items.AIR) {
            throw new IllegalStateException("There is no item for " + item);
        }
        return PlatformItems.id(item.asItem());
    }
}
