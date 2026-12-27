package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.compat.jei.RecipeView.Role;
import com.tonywww.dustandash.content.reactor.ReactorBlocks;
import com.tonywww.dustandash.content.reactor.chamber.Aim;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentChamberEntity;
import com.tonywww.dustandash.content.reactor.chamber.BombardmentRecipe;
import com.tonywww.dustandash.content.reactor.client.BombardmentChamberScreen;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes.Loaded;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The pages of the bombardment chamber: one for every step of a recipe, so that each product is found with its own dose. */
public final class BombardmentView {
    private static final int SLOT_Y = 7;
    private static final int MATERIAL_X = 6;
    private static final int ADDITIONS_X = 38;
    private static final int OUTPUTS_X = 126;
    private static final int SPACING = 18;
    private static final int ARROW_X = 95;
    private static final int ARROW_LENGTH = 26;
    /** The dose is written in the colour of neutrons, dark enough for a light page. */
    private static final int NEUTRON = 0xFF8A6D10;

    static final RecipeView<Aim> VIEW = new RecipeView<>(BombardmentRecipe.KIND.name(), () -> ReactorBlocks.BOMBARDMENT_CHAMBER.get().getName(),
        ReactorBlocks.BOMBARDMENT_CHAMBER, BombardmentView::pages, 166, 44, BombardmentView::slots, BombardmentView::draw,
        new RecipeView.ClickArea(BombardmentChamberScreen.class, 92, 65, 40, 34));

    private BombardmentView() {
    }

    /** First the recipes with additions, then what metals become. Metals that no installed mod has, have no page. */
    public static List<Loaded<Aim>> pages(Level level) {
        return BombardmentRecipe.KIND.all(level).stream()
            .filter(loaded -> !loaded.recipe().material().ingredient().stacks().isEmpty())
            .sorted(Comparator.comparing((Loaded<BombardmentRecipe> loaded) -> loaded.recipe().additions().isEmpty()).thenComparing(Loaded::id))
            .flatMap(loaded -> Aim.all(loaded).stream())
            .map(aim -> new Loaded<>(aim.source().id() + "/" + aim.index(), aim))
            .toList();
    }

    private static List<ItemStack> stacks(BombardmentRecipe.Part part) {
        return part.ingredient().stacks().stream().map(stack -> {
            ItemStack counted = stack.copy();
            counted.setCount(part.count());
            return counted;
        }).toList();
    }

    private static void slots(Aim aim, RecipeView.Slots slots) {
        slots.add(Role.INPUT, MATERIAL_X, SLOT_Y, stacks(aim.recipe().material())).framed();
        List<BombardmentRecipe.Part> additions = aim.recipe().additions();
        for (int index = 0; index < additions.size(); index++) {
            slots.add(Role.INPUT, ADDITIONS_X + index * SPACING, SLOT_Y, stacks(additions.get(index))).framed();
        }
        List<ItemStack> results = aim.step().results();
        for (int index = 0; index < results.size(); index++) {
            slots.add(Role.OUTPUT, OUTPUTS_X + index * SPACING, SLOT_Y, results.get(index)).framed();
        }
    }

    private static void draw(Aim aim, Canvas canvas) {
        if (!aim.recipe().additions().isEmpty()) {
            Icons.plus(canvas, 28, SLOT_Y + 5, Icons.GREY);
        }
        Icons.right(canvas, ARROW_X, SLOT_Y + 8, ARROW_LENGTH, Icons.GREY);
        Icons.centered(canvas, Component.literal(String.format(Locale.ROOT, "%,d", aim.step().dose())), ARROW_X + ARROW_LENGTH / 2, SLOT_Y + 15, NEUTRON);
        Icons.time(canvas, aim.step().dose() / BombardmentChamberEntity.NEUTRONS_PER_ITEM, ARROW_X + ARROW_LENGTH / 2, SLOT_Y + 26);
    }
}
