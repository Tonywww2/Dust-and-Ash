package com.tonywww.dustandash.core.recipe;

import com.tonywww.dustandash.platform.recipe.PlatformIngredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * A recipe of one of the mod's machines: plain data and the test against the machine's slots. The recipe manager, reading
 * and syncing are the business of {@link com.tonywww.dustandash.platform.recipe.PlatformRecipes}.
 */
public interface MachineRecipe {
    /** Whether the machine's slots fulfil the recipe. */
    boolean matches(Container slots);

    /** Every input slot in order. */
    List<PlatformIngredient> ingredients();

    /** The single result, or an empty stack for recipes that give several. Copy it before handing it out. */
    default ItemStack result() {
        return ItemStack.EMPTY;
    }

    /** Writes what the recipe's network reader reads. */
    void write(FriendlyByteBuf buffer);
}
