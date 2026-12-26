package com.tonywww.dustandash.dev;

import com.tonywww.dustandash.content.boss.data.BossLootData;
import com.tonywww.dustandash.content.data.AdvancementData;
import com.tonywww.dustandash.content.data.BlockLootData;
import com.tonywww.dustandash.content.data.TagData;
import com.tonywww.dustandash.content.equipment.EquipmentItems;
import com.tonywww.dustandash.content.recipes.data.RecipeData;
import com.tonywww.dustandash.content.world.data.VacuumLootData;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;

/**
 * What the data run writes. Only Forge 1.20.1 has one; the build leaves this class, the generators and their tools out on the
 * other versions and converts the written files for them (docs/MULTIVERSION.md).
 */
public final class DataRun {
    private DataRun() {
    }

    /** Called by the loader entrypoint in the development environment. */
    public static void register() {
        PlatformDatagen.register("Tags", TagData::write);
        PlatformDatagen.register("Block loot", BlockLootData::write);
        PlatformDatagen.register("Vacuum loot", VacuumLootData::write);
        PlatformDatagen.register("Boss loot", out -> BossLootData.write(out, EquipmentItems.OUTSIDE_RIFT));
        PlatformDatagen.register("Recipes", RecipeData::write);
        PlatformDatagen.register("Advancements", AdvancementData::write);
    }
}
