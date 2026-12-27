package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.compat.jei.RecipeView.Role;
import com.tonywww.dustandash.content.illumiarm.IllumiarmBlocks;
import com.tonywww.dustandash.content.illumiarm.IllumiarmItems;
import com.tonywww.dustandash.content.illumiarm.client.IllumiarmTooltips;
import com.tonywww.dustandash.content.illumiarm.flower.LampFlower;
import com.tonywww.dustandash.content.illumiarm.part.Core;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.Petal;
import com.tonywww.dustandash.content.illumiarm.part.Reaction;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.item.PlatformItems;
import com.tonywww.dustandash.platform.recipe.PlatformRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The pages about Illumiarms: what each part does, which two marks react, and how a petal is grown. No recipe says that; it is in the
 * data packs' files, which the server sends after JEI has started, see {@link Parts#onReceive}. Unlike the pages of the machines these
 * have words on them, on a dark ground as in a tooltip.
 */
public final class IllumiarmViews {
    private static final int WIDTH = 200;
    private static final int GROUND = 0xF0160F20;
    private static final int EDGE = 0xFF3A2C5C;
    private static final int LINE = 9;
    private static final int PADDING = 4;

    private static final RecipeView<Part> PARTS = view("illumiarm_parts", "jei.dustandash.illumiarm_parts", IllumiarmViews::parts, 124,
        IllumiarmViews::partSlots, IllumiarmViews::drawPart);
    private static final RecipeView<Reaction> REACTIONS = view("illumiarm_reactions", "jei.dustandash.illumiarm_reactions",
        parts -> List.copyOf(parts.reactions()), 68, IllumiarmViews::reactionSlots, IllumiarmViews::drawReaction);
    private static final RecipeView<Petal> FLOWERS = view("lamp_flower", "jei.dustandash.lamp_flower", IllumiarmViews::grown, 84,
        IllumiarmViews::flowerSlots, IllumiarmViews::drawFlower);

    public static final List<RecipeView<?>> ALL = List.of(PARTS, REACTIONS, FLOWERS);

    private IllumiarmViews() {
    }

    private static <P extends Part> RecipeView<P> view(String name, String title, Function<Parts, List<P>> pages, int height,
                                                       BiConsumer<P, RecipeView.Slots> slots, BiConsumer<P, Canvas> drawing) {
        return new RecipeView<>(name, () -> Component.translatable(title), () -> Blocks.AIR,
            level -> pages.apply(Parts.received()).stream().map(part -> new PlatformRecipes.Loaded<>(
                ModInfo.MOD_ID + ":" + name + "/" + Parts.kind(part).folder() + "/" + part.id().replace(':', '/'), part)).toList(),
            WIDTH, height, slots, drawing, null);
    }

    /** What a view is about, which JEI shows beside its pages: a machine, or here an item. */
    public static List<ItemStack> stations(RecipeView<?> view) {
        if (view == FLOWERS) {
            return List.of(new ItemStack(IllumiarmBlocks.LAMP_FLOWER.get()));
        }
        return ALL.contains(view) ? IllumiarmItems.BODIES.stream().map(body -> new ItemStack(body.get())).toList()
            : List.of(new ItemStack(view.machine().get()));
    }

    /** What the tab of a view shows. */
    public static ItemStack icon(RecipeView<?> view) {
        return view == REACTIONS ? new ItemStack(IllumiarmItems.SMELT_CORE.get()) : stations(view).get(0);
    }

    /** Text on a dark ground. If there is too much of it the letters get smaller, but only so that they still consist of whole pixels. */
    private static void words(Canvas canvas, List<Component> lines, int top, int bottom) {
        canvas.fill(0, top, WIDTH, bottom, EDGE);
        canvas.fill(1, top + 1, WIDTH - 1, bottom - 1, GROUND);
        int pixels = Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
        for (int size = pixels; size > 0; size--) {
            float scale = (float) size / pixels;
            int width = (int) ((WIDTH - 2 * PADDING) / scale);
            int height = lines.stream().mapToInt(line -> rows(line, width)).sum() * LINE;
            if (height * scale <= bottom - top - 2 * PADDING + 2 || size == 1) {
                canvas.scaled(PADDING, top + PADDING, scale, () -> {
                    int y = 0;
                    for (Component line : lines) {
                        canvas.wrappedText(line, 0, y, width, 0xFFFFFFFF);
                        y += rows(line, width) * LINE;
                    }
                });
                return;
            }
        }
    }

    private static int rows(Component line, int width) {
        return Minecraft.getInstance().font.split(line, width).size();
    }

    // Parts: the item, its name, what kind it is and what it costs, and below that what it does.

    private static List<Part> parts(Parts parts) {
        return Stream.of(Part.Kind.BODY, Part.Kind.FORM, Part.Kind.MIRROR, Part.Kind.CORE, Part.Kind.PETAL).flatMap(kind -> parts.all(kind).stream())
            .map(Part.class::cast).filter(part -> !part.item().isEmpty()).toList();
    }

    private static List<ItemStack> stacks(String items) {
        return PlatformItems.named(items).stream().map(ItemStack::new).toList();
    }

    private static void partSlots(Part part, RecipeView.Slots slots) {
        slots.add(Role.INPUT, 4, 4, stacks(part.item())).framed();
    }

    private static void drawPart(Part part, Canvas canvas) {
        List<Component> lines = new ArrayList<>(IllumiarmTooltips.describe(Parts.received(), part, true));
        canvas.text(Parts.icon(part).getHoverName(), 27, 3, Icons.INK);
        canvas.text(Component.literal(lines.remove(0).getString()), 27, 14, Icons.GREY);
        words(canvas, lines, 26, 124);
    }

    // Reactions: the core of the mark that is there, the core of the one that comes, and the one that has both.

    @Nullable
    private static ItemStack core(String attack, String skill) {
        return Parts.received().all(Part.Kind.CORE).stream()
            .filter(part -> part instanceof Core core && core.attack().equals(attack) && core.skill().equals(skill))
            .map(Parts::icon).findFirst().orElse(null);
    }

    private static void reactionSlots(Reaction reaction, RecipeView.Slots slots) {
        slot(slots, 36, core(reaction.first(), reaction.first()));
        slot(slots, 78, core(reaction.second(), reaction.second()));
        slot(slots, 146, core(reaction.first(), reaction.second()));
    }

    private static void slot(RecipeView.Slots slots, int x, @Nullable ItemStack stack) {
        slots.add(Role.INPUT, x, 4, stack == null ? ItemStack.EMPTY : stack).framed();
    }

    private static void drawReaction(Reaction reaction, Canvas canvas) {
        Icons.plus(canvas, 61, 8, Icons.GREY);
        // One core that has both does the same.
        canvas.fill(114, 9, 126, 11, Icons.GREY);
        canvas.fill(114, 13, 126, 15, Icons.GREY);
        Parts parts = Parts.received();
        List<Component> lines = new ArrayList<>();
        Mark first = parts.mark(reaction.first());
        Mark second = parts.mark(reaction.second());
        if (first != null && second != null) {
            lines.add(Component.translatable("jei.dustandash.illumiarm_marks", IllumiarmTooltips.name(first), IllumiarmTooltips.name(second),
                Parts.name(Part.Kind.REACTION, reaction.id())));
        }
        lines.addAll(IllumiarmTooltips.describe(parts, reaction, true).stream().skip(1).toList());
        words(canvas, lines, 26, 68);
    }

    // Lamp flowers: the seed and the dust of all stages become a petal; a bar shows in which light.

    private static final int BAR_X = 36;
    private static final int BAR_Y = 29;
    private static final int CELL = 8;
    private static final int BRIGHTEST = 15;
    private static final int DARK = 0x14121C;
    private static final int BRIGHT = 0xFFE9A8;

    private static List<Petal> grown(Parts parts) {
        return parts.petals().stream().filter(petal -> petal.flower() != null).toList();
    }

    private static void flowerSlots(Petal petal, RecipeView.Slots slots) {
        Petal.Flower flower = petal.flower();
        ItemStack seed = new ItemStack(IllumiarmBlocks.LAMP_FLOWER.get());
        slots.add(Role.INPUT, 20, 5, seed).framed();
        if (!flower.dust().isEmpty()) {
            slots.add(Role.INPUT, 56, 5, PlatformItems.named(flower.dust()).stream().map(item -> new ItemStack(item, LampFlower.RIPE)).toList()).framed();
        }
        ItemStack result = Parts.icon(petal).copy();
        result.setCount(flower.count());
        slots.add(Role.OUTPUT, 116, 5, result).framed();
        if (flower.seedChance() > 0) {
            slots.add(Role.SHOWN, 138, 5, seed).framed();
        }
    }

    private static void drawFlower(Petal petal, Canvas canvas) {
        Petal.Flower flower = petal.flower();
        Icons.plus(canvas, 42, 9, Icons.GREY);
        if (flower.dust().isEmpty()) {
            Icons.gone(canvas, 56, 5, Icons.GREY);
            Icons.forbidden(canvas, 59, 8);
        }
        Icons.right(canvas, 80, 13, 28, Icons.GREY);
        if (flower.seedChance() > 0) {
            canvas.text(Component.literal(Math.round(flower.seedChance() * 100) + "%"), 159, 10, Icons.INK);
        }
        canvas.fill(BAR_X - 1, BAR_Y - 1, BAR_X + (BRIGHTEST + 1) * CELL + 1, BAR_Y + CELL + 1, Icons.INK);
        for (int light = 0; light <= BRIGHTEST; light++) {
            int x = BAR_X + light * CELL;
            canvas.fill(x, BAR_Y, x + CELL, BAR_Y + CELL, 0xFF000000 | mixed(light / (float) BRIGHTEST));
            if (!flower.likes(light)) {
                Icons.cross(canvas, x + 1, BAR_Y + 1, Icons.RED);
            }
        }
        Component most = Component.literal(String.valueOf(BRIGHTEST));
        canvas.text(Component.literal("0"), BAR_X - 9, BAR_Y, Icons.INK);
        canvas.text(most, BAR_X + (BRIGHTEST + 1) * CELL + 4, BAR_Y, Icons.INK);
        words(canvas, List.of(IllumiarmTooltips.growth(flower)), 43, 84);
    }

    private static int mixed(float part) {
        int color = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int dark = DARK >> shift & 0xFF;
            color = color << 8 | Math.round(dark + ((BRIGHT >> shift & 0xFF) - dark) * part);
        }
        return color;
    }
}
