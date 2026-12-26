package com.tonywww.dustandash.content.boss.data;

import com.tonywww.dustandash.content.boss.Imprint;
import com.tonywww.dustandash.content.boss.Rite;
import com.tonywww.dustandash.core.datagen.LootFile;
import com.tonywww.dustandash.platform.datagen.PlatformDatagen;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Writes what everyone gets who has given their blood, once the boss is gone. */
public final class BossLootData {
    private BossLootData() {
    }

    public static void write(PlatformDatagen.Output out, Supplier<Item> rift) {
        new LootFile("minecraft:empty", 1).item(rift, 1).pool(1).item(Imprint.ITEM, 1).save(out, Rite.REWARD);
    }
}
