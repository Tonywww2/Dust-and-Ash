package com.tonywww.dustandash.core.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Numbers for item tooltips, all in the same colour and with the units of the language files. */
public final class ExactValues {
    private static final String SYSTEM = "tooltip.dustandash.system.";

    private ExactValues() {
    }

    private static MutableComponent highlighted(MutableComponent text) {
        return text.withStyle(ChatFormatting.YELLOW);
    }

    public static Component literal(String value) {
        return highlighted(Component.literal(value));
    }

    public static Component number(double value) {
        return literal(format(value, 4));
    }

    /** 0.25 becomes 25 %. */
    public static Component percent(double value) {
        return highlighted(Component.translatable(SYSTEM + "percent", format(value * 100D, 2)));
    }

    public static Component seconds(int ticks) {
        return highlighted(plainSeconds(ticks));
    }

    private static MutableComponent plainSeconds(int ticks) {
        return Component.translatable(SYSTEM + "seconds", format(ticks / 20D, 2));
    }

    public static Component minutes(double value) {
        return highlighted(Component.translatable(SYSTEM + "minutes", format(value, 2)));
    }

    public static Component blocks(double value) {
        return highlighted(Component.translatable(SYSTEM + "blocks", format(value, 2)));
    }

    public static Component range(int minimum, int maximum) {
        return highlighted(Component.translatable(SYSTEM + "range", minimum, maximum));
    }

    public static Component bool(boolean value) {
        return highlighted(Component.translatable(SYSTEM + (value ? "enabled" : "disabled")));
    }

    /** An effect's level, as players count it, and its duration. */
    public static Component effect(int level, int durationTicks) {
        return highlighted(Component.translatable(SYSTEM + "effect", level, plainSeconds(durationTicks)));
    }

    private static String format(double value, int maxFractionDigits) {
        return BigDecimal.valueOf(value).setScale(maxFractionDigits, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
