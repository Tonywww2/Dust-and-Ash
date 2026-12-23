package com.tonywww.dustandash.core.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import com.tonywww.dustandash.platform.item.PlatformBlocks;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.function.Function;
import java.util.function.Supplier;

/** A tag to be written. The entries keep their order. */
public final class TagFile<T> {
    private final PlatformDatagen.Kind kind;
    private final TagKey<T> tag;
    private final Function<T, String> id;
    private final JsonArray values = new JsonArray();

    private TagFile(PlatformDatagen.Kind kind, TagKey<T> tag, Function<T, String> id) {
        this.kind = kind;
        this.tag = tag;
        this.id = id;
    }

    public static TagFile<Item> items(TagKey<Item> tag) {
        return new TagFile<>(PlatformDatagen.Kind.ITEM_TAG, tag, RecipeJson::id);
    }

    public static TagFile<Block> blocks(TagKey<Block> tag) {
        return new TagFile<>(PlatformDatagen.Kind.BLOCK_TAG, tag, PlatformBlocks::id);
    }

    @SafeVarargs
    public final TagFile<T> add(T... entries) {
        for (T entry : entries) {
            values.add(id.apply(entry));
        }
        return this;
    }

    @SafeVarargs
    public final TagFile<T> add(Supplier<T>... entries) {
        for (Supplier<T> entry : entries) {
            values.add(id.apply(entry.get()));
        }
        return this;
    }

    @SafeVarargs
    public final TagFile<T> addTags(TagKey<T>... tags) {
        for (TagKey<T> other : tags) {
            values.add("#" + other.location());
        }
        return this;
    }

    /** Entries of other mods, which count only where they exist. */
    public TagFile<T> addOptional(String... ids) {
        for (String other : ids) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", other);
            entry.addProperty("required", false);
            values.add(entry);
        }
        return this;
    }

    public void save(PlatformDatagen.Output output) {
        JsonObject json = new JsonObject();
        json.add("values", values);
        output.write(kind, tag.location().toString(), json);
    }
}
