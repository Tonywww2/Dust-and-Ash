package com.tonywww.dustandash.platform.data;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.List;
//? if neoforge {
/*import net.minecraft.core.registries.Registries;
*///?}

/** Loot tables of the mod that no block or mob owns. */
public final class PlatformLoot {
    private PlatformLoot() {
    }

    /** Rolls {@code dustandash:<path>} with the given luck. */
    public static List<ItemStack> roll(ServerLevel level, String path, float luck) {
        //? if forge {
        LootTable table = level.getServer().getLootData().getLootTable(PlatformIdentifier.id(path));
        //?} else {
        /*LootTable table = level.getServer().reloadableRegistries().getLootTable(PlatformIdentifier.key(Registries.LOOT_TABLE, path));
        *///?}
        return table.getRandomItems(new LootParams.Builder(level).withLuck(luck).create(LootContextParamSets.EMPTY));
    }
}
