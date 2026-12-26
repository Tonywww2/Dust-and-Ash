package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossEntity;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.platform.client.gui.Canvas;

/**
 * The name of the boss at the top of the screen. It has no letters, but a sign for each phase: for the line, the surface, the solid,
 * and for what cannot be said. Under each of them is the health of that phase, and what is defeated falls apart.
 */
final class BossBar {
    private static final int SCALE = 2;
    private static final int WIDTH = Signs.SIDE * SCALE;
    private static final int GAP = 6;
    private static final int TOP = 6;
    private static final int BAR_HEIGHT = 3;
    private static final int INK = 0xFFF5F1E8;
    private static final int RED = 0xFFB5462F;
    private static final int LIT = 0xFFFFFFFF;
    private static final int FAINT = 0x60F5F1E8;
    private static final int SHADE = 0x90000000;

    private BossBar() {
    }

    static void draw(Canvas canvas, int screenWidth, BossEntity boss) {
        Plan plan = boss.plan();
        int phase = boss.phase();
        int beat = (int) boss.beat(0);
        // While it counts in it says its name.
        int said = plan.move() == Move.COUNT_IN ? beat : plan.move() == Move.SHIFT ? beat - 1 : -1;
        boolean speaks = said >= 0 && said < Signs.COUNT;
        int left = (screenWidth - Signs.COUNT * WIDTH - (Signs.COUNT - 1) * GAP) / 2;
        for (int i = 0; i < Signs.COUNT; i++) {
            int x = left + i * (WIDTH + GAP);
            boolean gone = i < phase - 1;
            int color = speaks ? i == said ? LIT : FAINT : gone ? FAINT : i == phase - 1 ? RED : INK;
            sign(canvas, i, x + 1, TOP + 1, SHADE, gone);
            sign(canvas, i, x, TOP, color, gone);
            int bar = TOP + WIDTH + 3;
            canvas.fill(x - 1, bar - 1, x + WIDTH + 1, bar + BAR_HEIGHT + 1, SHADE);
            double health = gone ? 0 : i == phase - 1 ? boss.phaseHealth() : 1;
            canvas.fill(x, bar, x + (int) Math.ceil(WIDTH * health), bar + BAR_HEIGHT, i == phase - 1 ? RED : INK);
        }
    }

    /** @param broken whether most of it is missing */
    private static void sign(Canvas canvas, int sign, int left, int top, int color, boolean broken) {
        Signs.draw(sign, (from, to, y) -> {
            for (int x = from, end; x < to; x = end + 1) {
                end = x;
                while (end < to && !(broken && (end * 7 + y * 13 + end * y) % 10 >= 3)) {
                    end++;
                }
                if (end > x) {
                    canvas.fill(left + x * SCALE, top + y * SCALE, left + end * SCALE, top + (y + 1) * SCALE, color);
                }
            }
        });
    }
}
