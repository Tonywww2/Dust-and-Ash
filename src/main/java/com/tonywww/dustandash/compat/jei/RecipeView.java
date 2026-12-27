package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.core.recipe.MachineRecipe;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A kind of page in JEI. The pages explain themselves with pictures; the only writing on them is numbers and seconds.
 *
 * @param name      the id of the kind is {@code dustandash:<name>}
 * @param machine   the block that stands for the kind and that does the work
 * @param recipes   what there is a page for
 * @param slots     puts the items and fluids of a page into slots
 * @param drawing   draws everything else on a page, below the slots and relative to its upper left corner
 * @param clickArea the part of the machine's screen that opens the pages, if there is one
 */
public record RecipeView<R>(String name, Supplier<Component> title, Supplier<Block> machine, Function<Level, List<PlatformRecipes.Loaded<R>>> recipes,
                            int width, int height, BiConsumer<R, Slots> slots, BiConsumer<R, Canvas> drawing, @Nullable ClickArea clickArea) {
    /** The recipes of a machine. */
    static <R extends MachineRecipe> RecipeView<R> of(PlatformRecipes.Kind<R> kind, Supplier<Block> machine, int width, int height,
                                                      BiConsumer<R, Slots> slots, BiConsumer<R, Canvas> drawing, ClickArea clickArea) {
        return new RecipeView<>(kind.name(), () -> machine.get().getName(), machine, kind::all, width, height, slots, drawing, clickArea);
    }

    /** What JEI finds a page by. */
    public enum Role {
        INPUT,
        OUTPUT,
        /** Needed, but not used up. */
        KEPT,
        /** Only there to be looked at: the page is not found by it. */
        SHOWN
    }

    /** Takes the slots of a page. A slot is 16 × 16 pixels; without a stack it stays empty. */
    public interface Slots {
        Slot add(Role role, int x, int y, List<ItemStack> stacks);

        /** One block of a fluid. */
        Slot add(Role role, int x, int y, Fluid fluid);

        default Slot add(Role role, int x, int y, ItemStack stack) {
            return add(role, x, y, List.of(stack));
        }
    }

    /** A slot that has been added. */
    public interface Slot {
        /** Draws the usual frame around it, for places where the picture has none. */
        Slot framed();

        /** A line below the name of what is in it. */
        Slot note(Component note);
    }

    /** A rectangle on a machine's screen. */
    public record ClickArea(Class<? extends AbstractContainerScreen<?>> screen, int x, int y, int width, int height) {
    }
}
