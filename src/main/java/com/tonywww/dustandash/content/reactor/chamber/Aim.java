package com.tonywww.dustandash.content.reactor.chamber;

import com.tonywww.dustandash.platform.recipe.PlatformRecipes.Loaded;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Something the chamber can make of what is in it: one step of a recipe. */
public record Aim(Loaded<BombardmentRecipe> source, int index) {
    /** The smallest dose first. */
    static final Comparator<Aim> ORDER = Comparator.comparingInt((Aim aim) -> aim.step().dose()).thenComparing(aim -> aim.source().id());

    /** Every step of a recipe. */
    public static List<Aim> all(Loaded<BombardmentRecipe> source) {
        return IntStream.range(0, source.recipe().steps().size()).mapToObj(index -> new Aim(source, index)).toList();
    }

    public BombardmentRecipe recipe() {
        return source.recipe();
    }

    public BombardmentRecipe.Step step() {
        return recipe().steps().get(index);
    }

    /** Everything that can be made of {@code material} with exactly these additions, the smallest dose first. Both sides find the same. */
    public static List<Aim> find(Level level, ItemStack material, Collection<ItemStack> additions) {
        List<Aim> aims = new ArrayList<>();
        if (!material.isEmpty()) {
            for (Loaded<BombardmentRecipe> loaded : BombardmentRecipe.KIND.all(level)) {
                if (loaded.recipe().material().ingredient().test(material) && loaded.recipe().asksFor(additions)) {
                    aims.addAll(all(loaded));
                }
            }
        }
        aims.sort(ORDER);
        return aims;
    }
}
