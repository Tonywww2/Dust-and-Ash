package com.tonywww.dustandash.content.recipes.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.machine.data.IntegrateFile;
import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.core.datagen.RecipeFile;
import com.tonywww.dustandash.core.datagen.RecipeJson;
import com.tonywww.dustandash.core.datagen.WorkstationJson;
import com.tonywww.dustandash.platform.datagen.DataFormat;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

import static com.tonywww.dustandash.core.datagen.RecipeJson.item;
import static com.tonywww.dustandash.core.datagen.RecipeJson.tag;
import static com.tonywww.dustandash.platform.datagen.DataFormat.commonTag;

/** Recipes for the items of other mods, and the guide books, which are Patchouli's. */
final class CompatRecipes {
    private static final String BOOKS = "patchouli";
    private static final String GUIDE = "dustandash:dustandash_guide_book";

    private final PlatformDatagen.Output out;

    private CompatRecipes(PlatformDatagen.Output out) {
        this.out = out;
    }

    static void write(PlatformDatagen.Output out) {
        CompatRecipes recipes = new CompatRecipes(out);
        recipes.smith("ae2", "ae2/certus_quartz_crystal", "gems/quartz", MaterialItems.ELECTRON);
        recipes.smith("ars_nouveau", "ars/blue_archwood_sapling", "sapling", ElementItems.SEEP_DUST);
        recipes.smith("ars_nouveau", "ars/green_archwood_sapling", "sapling", ElementItems.REPRODUCE_DUST);
        recipes.smith("ars_nouveau", "ars/mana_gem", "gems/lapis", MaterialItems.PURE_ENERGY);
        recipes.smith("ars_nouveau", "ars/purple_archwood_sapling", "sapling", ElementItems.EXTINGUISH_DUST);
        recipes.smith("ars_nouveau", "ars/red_archwood_sapling", "sapling", ElementItems.SMELT_DUST);
        recipes.save("integrateddynamics", "integrateddynamics/menril_sapling",
            IntegrateFile.integrate("integrateddynamics:menril_sapling")
                .level(1)
                .input(commonTag("sapling"))
                .input(Items.SPIDER_EYE)
                .input(ElementItems.ORDER_DUST)
                .input(ElementItems.CRYSTALLIZE_DUST)
                .input(ElementItems.ORDER_DUST)
                .toJson());
        recipes.jewel();
        recipes.guideBook();
        recipes.unwrittenBook();
    }

    /** All of them take order dust as the template. The file has the name of the result. */
    private void smith(String modId, String path, String base, Supplier<Item> addition) {
        String result = modId + path.substring(path.indexOf('/')).replace('/', ':');
        save(modId, path, WorkstationJson.smithing(item(ElementItems.ORDER_DUST), tag(commonTag(base)), item(addition), result));
    }

    private void jewel() {
        JsonArray ingredients = new JsonArray();
        ingredients.add(tag(commonTag("crops/carrot")));
        ingredients.add(item(MaterialItems.DUST_WITH_ENERGY));
        ingredients.add(item(ElementItems.CRYSTALLIZE_DUST));
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shapeless");
        recipe.add("ingredients", ingredients);
        recipe.add("result", RecipeJson.stack("umapyoi:jewel", 1));
        save("umapyoi", "umapyoi/jewel", recipe);
    }

    private void save(String modId, String path, JsonObject recipe) {
        RecipeFile.save(out, "compact/" + path, DataFormat.ifLoaded(modId, recipe));
    }

    private void guideBook() {
        JsonArray ingredients = new JsonArray();
        ingredients.add(item(Items.GRAVEL));
        ingredients.add(item(Items.BOOK));
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "patchouli:shapeless_book_recipe");
        recipe.add("ingredients", ingredients);
        recipe.addProperty("book", GUIDE);
        RecipeFile.save(out, "crafting/guide_book", recipe);
    }

    /** Pure darkness and the guide book. Without Patchouli there is no guide book; any other book will do. */
    private void unwrittenBook() {
        JsonObject guide = DataFormat.partialData("patchouli:guide_book", "{\"patchouli:book\":\"" + GUIDE + "\"}");
        RecipeFile.save(out, "crafting/unwritten_book", DataFormat.ifLoaded(BOOKS, unwritten(guide)));
        RecipeFile.save(out, "crafting/unwritten_book_from_book", DataFormat.ifMissing(BOOKS, unwritten(item(Items.BOOK))));
    }

    private static JsonObject unwritten(JsonObject book) {
        JsonArray ingredients = new JsonArray();
        ingredients.add(item(MaterialItems.PURE_DARKNESS));
        ingredients.add(book);
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shapeless");
        recipe.add("ingredients", ingredients);
        recipe.add("result", RecipeJson.stack(RecipeJson.id(Chapter.BOOK.get()), 1));
        return recipe;
    }
}
