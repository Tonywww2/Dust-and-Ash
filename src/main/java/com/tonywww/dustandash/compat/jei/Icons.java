package com.tonywww.dustandash.compat.jei;

import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The small signs that take the place of words on JEI's pages. */
final class Icons {
    static final int INK = 0xFF404040;
    static final int GREY = 0xFF7A7A7A;
    static final int RED = 0xFFC03028;
    static final int GREEN = 0xFF1E8A38;

    // One character is one pixel, and a space leaves it free.
    private static final String[] CLOCK = {
        "  ###  ",
        " #   # ",
        "#  #  #",
        "#  ## #",
        "#     #",
        " #   # ",
        "  ###  "};
    private static final String[] LOOP = {
        "  #### #",
        " #    ##",
        "#    ###",
        "#       ",
        "       #",
        "###    #",
        "##    # ",
        "# ####  "};
    private static final String[] FORBIDDEN = {
        "   #####   ",
        "  #     #  ",
        " ##      # ",
        "#  #      #",
        "#   #     #",
        "#    #    #",
        "#     #   #",
        "#      #  #",
        " #      ## ",
        "  #     #  ",
        "   #####   "};
    private static final int ARROW_HEAD = 3;

    private Icons() {
    }

    /** Something takes time. 7 × 7 pixels. */
    static void clock(Canvas canvas, int x, int y) {
        draw(canvas, CLOCK, x, y, INK);
    }

    /** Something comes back. 8 × 8 pixels. */
    static void loop(Canvas canvas, int x, int y) {
        draw(canvas, LOOP, x, y, GREEN);
    }

    /** Nothing may go there. 11 × 11 pixels. */
    static void forbidden(Canvas canvas, int x, int y) {
        draw(canvas, FORBIDDEN, x, y, RED);
    }

    private static void draw(Canvas canvas, String[] rows, int x, int y, int argb) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                if (rows[row].charAt(column) != ' ') {
                    canvas.fill(x + column, y + row, x + column + 1, y + row + 1, argb);
                }
            }
        }
    }

    /** An arrow to the right around the line {@code y}, from {@code x} on. */
    static void right(Canvas canvas, int x, int y, int length, int argb) {
        int head = x + length - ARROW_HEAD;
        canvas.fill(x, y - 1, head, y + 1, argb);
        for (int i = 0; i < ARROW_HEAD; i++) {
            canvas.fill(head + i, y - ARROW_HEAD + i, head + i + 1, y + ARROW_HEAD - i, argb);
        }
    }

    /** An arrow to the left; {@code x} is its tip. */
    static void left(Canvas canvas, int x, int y, int length, int argb) {
        canvas.fill(x + ARROW_HEAD, y - 1, x + length, y + 1, argb);
        for (int i = 0; i < ARROW_HEAD; i++) {
            canvas.fill(x + ARROW_HEAD - 1 - i, y - ARROW_HEAD + i, x + ARROW_HEAD - i, y + ARROW_HEAD - i, argb);
        }
    }

    /** An arrow down around the line {@code x}, from {@code y} on. */
    static void down(Canvas canvas, int x, int y, int length, int argb) {
        int head = y + length - ARROW_HEAD;
        canvas.fill(x - 1, y, x + 1, head, argb);
        for (int i = 0; i < ARROW_HEAD; i++) {
            canvas.fill(x - ARROW_HEAD + i, head + i, x + ARROW_HEAD - i, head + i + 1, argb);
        }
    }

    /** 8 × 8 pixels. */
    static void plus(Canvas canvas, int x, int y, int argb) {
        canvas.fill(x, y + 3, x + 8, y + 5, argb);
        canvas.fill(x + 3, y, x + 5, y + 8, argb);
    }

    /** 5 × 5 pixels. */
    static void cross(Canvas canvas, int x, int y, int argb) {
        for (int i = 0; i < 5; i++) {
            canvas.fill(x + i, y + i, x + i + 1, y + i + 1, argb);
            canvas.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, argb);
        }
    }

    /** A dashed frame of 18 × 18 pixels around a place of 16 × 16 at (x, y) that becomes empty. */
    static void gone(Canvas canvas, int x, int y, int argb) {
        int left = x - 1;
        int top = y - 1;
        for (int i = 0; i < 18; i += 4) {
            canvas.fill(left + i, top, left + i + 2, top + 1, argb);
            canvas.fill(left + i, top + 17, left + i + 2, top + 18, argb);
            canvas.fill(left, top + i, left + 1, top + i + 2, argb);
            canvas.fill(left + 17, top + i, left + 18, top + i + 2, argb);
        }
    }

    static void centered(Canvas canvas, Component text, int x, int y, int argb) {
        canvas.text(text, x - canvas.width(text) / 2, y, argb);
    }

    /** A clock and how long something takes, in seconds, with the middle at {@code x}. */
    static void time(Canvas canvas, int ticks, int x, int y) {
        Component text = Component.translatable("jei.dustandash.seconds", seconds(ticks));
        int left = x - (9 + canvas.width(text)) / 2;
        clock(canvas, left, y);
        canvas.text(text, left + 9, y, INK);
    }

    /** {@link Integer#MAX_VALUE} is for work that never ends, because the configuration has stopped the machine. */
    static String seconds(int ticks) {
        return ticks == Integer.MAX_VALUE ? "∞"
            : BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(20), 2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
