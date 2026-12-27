package com.tonywww.dustandash.compat.recipe;

import com.tonywww.dustandash.platform.item.PlatformItems;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The results of a recipe as players count them: each item once with all that the recipe gives of it. */
public final class MergedResults {
    private MergedResults() {
    }

    /** New stacks in the order of the results, without the empty ones. */
    public static List<ItemStack> of(List<ItemStack> results) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack result : results) {
            if (!result.isEmpty()) {
                merged.stream().filter(stack -> PlatformItems.sameStack(stack, result)).findFirst()
                    .ifPresentOrElse(stack -> stack.grow(result.getCount()), () -> merged.add(result.copy()));
            }
        }
        return merged;
    }
}
