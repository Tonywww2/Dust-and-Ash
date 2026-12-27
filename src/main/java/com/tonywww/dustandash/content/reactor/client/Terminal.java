package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** What the screens of the reactor have in common: they look like an old terminal. */
final class Terminal {
    static final int TEXT = 0xB9E6BC;
    static final int TEXT_BRIGHT = 0xD9F5CD;
    static final int TEXT_DIM = 0x71977A;
    static final int HEAT = 0xFFD07158;
    static final int COLD = 0xFF5FA8C4;
    static final int NEUTRON = 0xFFD0C05C;
    static final int ENERGY = 0xFF62B99A;
    static final int WARNING = 0xD5BC63;
    static final int ERROR = 0xDD6A59;
    static final int TRACK = 0xFF0B100D;
    private static final int BUTTON = 0xFF1C2A20;
    private static final int BUTTON_HOVERED = 0xFF35553F;

    private Terminal() {
    }

    static void drawBar(Canvas canvas, int x, int y, int width, double share, int color) {
        canvas.fill(x, y, x + width, y + 4, TRACK);
        int filled = Math.max(0, Math.min((int) Math.round(width * share), width));
        if (filled > 0) {
            canvas.fill(x, y, x + filled, y + 4, color);
        }
    }

    /** A bar of the temperature. The best one is in the middle, where a mark stands; it is blue below and red above. */
    static void drawTemperature(Canvas canvas, int x, int y, int width, double temperature) {
        drawBar(canvas, x, y, width, temperature / 2, temperatureColor(temperature));
        canvas.fill(x + width / 2, y - 1, x + width / 2 + 1, y + 5, 0xFF000000 | TEXT_BRIGHT);
    }

    static int temperatureColor(double temperature) {
        return isGood(temperature) ? ENERGY : temperature < 1 ? COLD : HEAT;
    }

    /** Close enough to the best temperature that nothing is worth changing. */
    static boolean isGood(double temperature) {
        return Math.abs(temperature - 1) <= 0.2;
    }

    static void drawRightAligned(Canvas canvas, Component text, int right, int y, int color) {
        canvas.text(text, right - canvas.width(text), y, color);
    }

    /** The heading of a screen, without the colour that the name of the block may have. */
    static void drawTitle(Canvas canvas, Component title) {
        canvas.text(Component.literal("> " + ChatFormatting.stripFormatting(title.getString())), 7, 4, TEXT_BRIGHT);
    }

    /** Makes the text smaller if it is too wide. */
    static void drawFitted(Canvas canvas, Component text, int x, int y, int maximumWidth, int color) {
        int width = canvas.width(text);
        if (width <= maximumWidth) {
            canvas.text(text, x, y, color);
        } else {
            canvas.scaled(x, y, maximumWidth / (float) width, () -> canvas.text(text, 0, 0, color));
        }
    }

    static void drawButton(Canvas canvas, int x, int y, int width, int height, boolean hovered) {
        canvas.fill(x, y, x + width, y + height, hovered ? BUTTON_HOVERED : BUTTON);
    }

    /** A button of 7 × 9 with an arrow to the left (-1) or right (1). */
    static void drawArrow(Canvas canvas, int x, int y, int direction, boolean hovered) {
        drawButton(canvas, x, y, 7, 9, hovered);
        drawArrowHead(canvas, x + 3, y, direction);
    }

    /** A button of 11 × 9 with two arrows. */
    static void drawArrows(Canvas canvas, int x, int y, int direction, boolean hovered) {
        drawButton(canvas, x, y, 11, 9, hovered);
        drawArrowHead(canvas, x + 3, y, direction);
        drawArrowHead(canvas, x + 7, y, direction);
    }

    private static void drawArrowHead(Canvas canvas, int middle, int y, int direction) {
        for (int column = 0; column < 3; column++) {
            int left = middle + direction * (1 - column);
            canvas.fill(left, y + 4 - column, left + 1, y + 5 + column, 0xFF000000 | TEXT_BRIGHT);
        }
    }

    static String compact(long value) {
        long magnitude = Math.abs(value);
        if (magnitude >= 1_000_000_000L) {
            return String.format(Locale.ROOT, "%.2fG", value / 1_000_000_000D);
        }
        if (magnitude >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.2fM", value / 1_000_000D);
        }
        if (magnitude >= 10_000L) {
            return String.format(Locale.ROOT, "%.1fk", value / 1_000D);
        }
        return String.valueOf(value);
    }
}
