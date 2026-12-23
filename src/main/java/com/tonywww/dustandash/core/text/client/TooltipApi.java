package com.tonywww.dustandash.core.text.client;

import com.tonywww.dustandash.platform.client.ClientHooks;
import com.tonywww.dustandash.platform.client.PlatformClient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Explanations of items on hover: one summary line, or all details while Alt is held, and with Shift the variant of a line
 * that has numbers. The texts are the translations {@code tooltip.dustandash.gear.<key>.summary} and
 * {@code ….detail.<number>}, each with {@code .exact} for the numbers. Register during client setup.
 */
public final class TooltipApi {
    private static final String GEAR = "tooltip.dustandash.gear.";
    private static final String SYSTEM = "tooltip.dustandash.system.";
    private static final Object[] NO_ARGUMENTS = {};
    private static final Map<Item, Definition> DEFINITIONS = new IdentityHashMap<>();

    private TooltipApi() {
    }

    /** The numbers of a stack, in the order the translations use them. */
    @FunctionalInterface
    public interface Arguments {
        Object[] get(ItemStack stack);
    }

    /** Texts and numbers that replace the usual ones while {@code active} holds, below a heading that says why. */
    public record Alternative(BooleanSupplier active, String headingKey, String keySuffix, Arguments arguments) {
    }

    private record Definition(String key, int detailLines, int[] exactLines, Arguments arguments, Alternative alternative) {
        private boolean hasExactText() {
            return exactLines.length > 0;
        }

        private boolean isExact(int line) {
            return Arrays.stream(exactLines).anyMatch(exact -> exact == line);
        }
    }

    /** Called once on the physical client. */
    public static void bootstrap() {
        PlatformClient.onItemTooltip(TooltipApi::apply);
    }

    /** A text without numbers. */
    public static void plain(Item item, String key, int detailLines) {
        register(item, new Definition(key, detailLines, new int[0], stack -> NO_ARGUMENTS, null));
    }

    /** A text whose summary and {@code exactLines} (counted from 1) have a variant with numbers. */
    public static void exact(Item item, String key, int detailLines, int[] exactLines, Arguments arguments) {
        register(item, new Definition(key, detailLines, exactLines, arguments, null));
    }

    /** The same with other texts and numbers at times. */
    public static void exact(Item item, String key, int detailLines, int[] exactLines, Arguments arguments, Alternative alternative) {
        register(item, new Definition(key, detailLines, exactLines, arguments, Objects.requireNonNull(alternative)));
    }

    private static void register(Item item, Definition definition) {
        if (definition.detailLines() < 1 || Arrays.stream(definition.exactLines()).anyMatch(line -> line < 1 || line > definition.detailLines())) {
            throw new IllegalArgumentException("Line numbers out of range for " + definition.key());
        }
        if (DEFINITIONS.putIfAbsent(item, definition) != null) {
            throw new IllegalArgumentException("Duplicate tooltip definition for " + item);
        }
    }

    /** Puts the text of the stack's item below its name. */
    private static void apply(ItemStack stack, List<Component> tooltip) {
        Definition definition = DEFINITIONS.get(stack.getItem());
        if (definition == null) {
            return;
        }
        Alternative alternative = definition.alternative() != null && definition.alternative().active().getAsBoolean()
            ? definition.alternative() : null;
        String key = GEAR + definition.key() + (alternative == null ? "" : alternative.keySuffix());
        boolean detailed = ClientHooks.isAltDown();
        boolean exact = ClientHooks.isShiftDown() && definition.hasExactText();
        Object[] arguments = !exact ? NO_ARGUMENTS : (alternative == null ? definition.arguments() : alternative.arguments()).get(stack);

        List<Component> lines = new ArrayList<>();
        if (alternative != null) {
            lines.add(Component.translatable(alternative.headingKey()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
        if (detailed) {
            for (int line = 1; line <= definition.detailLines(); line++) {
                lines.add(text(key + ".detail." + line, exact && definition.isExact(line), arguments).withStyle(ChatFormatting.GRAY));
            }
        } else {
            lines.add(text(key + ".summary", exact, arguments).withStyle(ChatFormatting.WHITE));
            lines.add(keyPrompt("hold_alt", "Alt"));
        }
        if (definition.hasExactText() && !ClientHooks.isShiftDown()) {
            lines.add(keyPrompt("hold_shift", "Shift"));
        }
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
    }

    private static MutableComponent text(String key, boolean exact, Object[] arguments) {
        return exact ? Component.translatable(key + ".exact", arguments) : Component.translatable(key);
    }

    private static Component keyPrompt(String key, String keyName) {
        return Component.translatable(SYSTEM + key, Component.literal(keyName).withStyle(ChatFormatting.YELLOW)).withStyle(ChatFormatting.GRAY);
    }
}
