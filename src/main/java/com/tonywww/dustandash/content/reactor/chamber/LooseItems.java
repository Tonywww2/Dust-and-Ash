package com.tonywww.dustandash.content.reactor.chamber;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Items that lie in a ray instead of in a chamber. They absorb only a few of the neutrons and keep them, and they change as soon as they
 * have enough for something that needs no additions.
 */
public final class LooseItems {
    private LooseItems() {
    }

    /** Shares {@code neutrons} out among the items of a stack. */
    public static void bombard(ServerLevel level, ItemEntity entity, int neutrons) {
        ItemStack stack = entity.getItem();
        if (neutrons <= 0 || !stack.is(ModTags.Items.NEUTRON_CONTAINER)) {
            return;
        }
        int each = Math.max(1, neutrons / stack.getCount());
        int held = ItemNeutrons.get(stack) + each;
        List<Aim> aims = Aim.find(level, stack, List.of());
        for (int index = aims.size() - 1; index >= 0; index--) {
            Aim aim = aims.get(index);
            int crafts = stack.getCount() / aim.recipe().material().count();
            if (aim.step().dose() <= held && crafts > 0) {
                change(level, entity, aim, crafts);
                return;
            }
        }
        if (!ItemNeutrons.isFull(stack)) {
            ItemStack richer = stack.copy();
            ItemNeutrons.set(richer, held);
            entity.setItem(richer);
        }
    }

    private static void change(ServerLevel level, ItemEntity entity, Aim aim, int crafts) {
        ItemStack rest = entity.getItem().copy();
        rest.shrink(aim.recipe().material().count() * crafts);
        for (ItemStack result : aim.step().results()) {
            for (int left = result.getCount() * crafts; left > 0; left -= result.getMaxStackSize()) {
                ItemStack part = result.copy();
                part.setCount(Math.min(left, result.getMaxStackSize()));
                ItemEntity made = new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), part, 0, 0, 0);
                made.setDefaultPickUpDelay();
                level.addFreshEntity(made);
            }
        }
        if (rest.isEmpty()) {
            entity.discard();
        } else {
            entity.setItem(rest);
        }
    }
}
