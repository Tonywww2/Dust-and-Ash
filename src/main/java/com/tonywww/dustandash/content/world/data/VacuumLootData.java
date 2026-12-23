package com.tonywww.dustandash.content.world.data;

import com.tonywww.dustandash.content.material.ElementItems;
import com.tonywww.dustandash.content.world.VacuumLoot;
import com.tonywww.dustandash.core.datagen.LootFile;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;

/** Writes what the vacuums find in dust. */
public final class VacuumLootData {
    private VacuumLootData() {
    }

    public static void write(PlatformDatagen.Output out) {
        new LootFile("minecraft:empty", 2)
            .item(ElementItems.METAL_DUST, 2)
            .item(ElementItems.ORDER_DUST, 2)
            .item(ElementItems.EARTH_DUST, 2)
            .nothing(1)
            .save(out, VacuumLoot.HAND_VACUUM);
        new LootFile("minecraft:empty", 5)
            .item(ElementItems.METAL_DUST, 3)
            .item(ElementItems.ORDER_DUST, 2)
            .item(ElementItems.EARTH_DUST, 2)
            .item(ElementItems.LIFE_DUST, 1)
            .item(ElementItems.FIRE_DUST, 1)
            .nothing(1)
            .save(out, VacuumLoot.IRON_VACUUM);
    }
}
