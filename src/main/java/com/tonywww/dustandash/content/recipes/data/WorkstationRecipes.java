package com.tonywww.dustandash.content.recipes.data;

import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.material.MaterialBlocks;
import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.core.datagen.RecipeFile;
import com.tonywww.dustandash.core.datagen.WorkstationJson;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.function.Supplier;

import static com.tonywww.dustandash.core.datagen.RecipeJson.id;
import static com.tonywww.dustandash.core.datagen.RecipeJson.item;

/** Recipes of the furnaces, the stonecutter and the smithing table. */
final class WorkstationRecipes {
    private final PlatformDatagen.Output out;

    private WorkstationRecipes(PlatformDatagen.Output out) {
        this.out = out;
    }

    static void write(PlatformDatagen.Output out) {
        WorkstationRecipes recipes = new WorkstationRecipes(out);
        recipes.furnaces();
        recipes.smithing();
        recipes.stonecutting();
    }

    private void furnaces() {
        cook("blasting", "ash_steel_ingot", MaterialItems.RAW_ASH_STEEL, MaterialItems.ASH_STEEL_INGOT.get(), 0.2F, 300);
        cook("blasting", "carbon_fiber", MaterialItems.RAW_CARBON_FIBER, MaterialItems.CARBON_FIBER.get(), 0.4F, 600);
        cook("smelting", "charcoal", MaterialBlocks.LOG_PILE, Items.CHARCOAL, 6, 0.2F, 1200);
        cook("smelting", "dust_with_energy", ElementItems.METAL_DUST, MaterialItems.DUST_WITH_ENERGY.get(), 0.1F, 150);
        cook("smelting", "electron", MaterialItems.MAGNET, MaterialItems.ELECTRON.get(), 2, 0.2F, 600);
        cook("smelting", "lava_bucket", MaterialItems.ENERGIZED_COBBLESTONE_BUCKET, Items.LAVA_BUCKET, 1.0F, 6000);
        cook("blasting", "magma_block", MaterialBlocks.COOLED_MAGMA_BLOCK, Items.MAGMA_BLOCK, 1, 0.2F, 400);
        cook("smelting", "titanium_ingot", MaterialItems.TITANIUM_CHUNK, MaterialItems.TITANIUM_INGOT.get(), 0.2F, 200);
        cook("blasting", "titanium_scrap", MaterialItems.TITANIUM_SAND, MaterialItems.TITANIUM_SCRAP.get(), 0.4F, 6000);
        cook("blasting", "tungsten_ingot", MaterialItems.TUNGSTEN_DUST, MaterialItems.TUNGSTEN_INGOT.get(), 0.2F, 1200);
    }

    private void cook(String station, String name, Supplier<? extends ItemLike> input, Item result, float experience, int ticks) {
        RecipeFile.save(out, "smelting/" + name, WorkstationJson.cooking(station, item(input), id(result), experience, ticks));
    }

    private void cook(String station, String name, Supplier<? extends ItemLike> input, Item result, int count, float experience, int ticks) {
        RecipeFile.save(out, "smelting/" + name, WorkstationJson.cooking(station, item(input), id(result), count, experience, ticks));
    }

    private void smithing() {
        smith("energized_cobblestone_bucket", Items.BUCKET, MaterialBlocks.ENERGIZED_COBBLESTONE, MaterialItems.ENERGIZED_COBBLESTONE_BUCKET.get());
        smith("gravel", Items.COBBLESTONE, ElementItems.EARTH_DUST, Items.GRAVEL);
        smith("sand", Items.GRAVEL, ElementItems.EARTH_DUST, Items.SAND);
        smith("end_stone", Items.NETHERRACK, ElementItems.EXTINGUISH_DUST, Items.END_STONE);
    }

    /** All of them take earth dust as the template. */
    private void smith(String name, Item base, Supplier<? extends ItemLike> addition, Item result) {
        RecipeFile.save(out, "smithing/" + name,
            WorkstationJson.smithing(item(ElementItems.EARTH_DUST), item(base), item(addition), id(result)));
    }

    private void stonecutting() {
        coral("brain_coral", Items.BRAIN_CORAL_BLOCK, Items.BRAIN_CORAL, Items.BRAIN_CORAL_FAN);
        coral("bubble_coral", Items.BUBBLE_CORAL_BLOCK, Items.BUBBLE_CORAL, Items.BUBBLE_CORAL_FAN);
        coral("fire_coral", Items.FIRE_CORAL_BLOCK, Items.FIRE_CORAL, Items.FIRE_CORAL_FAN);
        coral("horn_coral", Items.HORN_CORAL_BLOCK, Items.HORN_CORAL, Items.HORN_CORAL_FAN);
        coral("tube_coral", Items.TUBE_CORAL_BLOCK, Items.TUBE_CORAL, Items.TUBE_CORAL_FAN);
    }

    private void coral(String name, Item block, Item coral, Item fan) {
        RecipeFile.save(out, "stonecutting/" + name, WorkstationJson.stonecutting(item(block), id(coral), 2));
        RecipeFile.save(out, "stonecutting/" + name + "_fan", WorkstationJson.stonecutting(item(block), id(fan), 2));
    }
}
