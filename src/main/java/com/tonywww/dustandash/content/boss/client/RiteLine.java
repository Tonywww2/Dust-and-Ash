package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the line around the ground. Where nobody has walked yet it is a crack that does not know where it runs: it leaps, frays, and
 * throws something up all the time, so that one sees it from the altar and above the grass. Where someone has walked it is a clean white
 * line.
 */
final class RiteLine {
    static final int PARTS = 180;
    private static final double CIRCLE = Math.PI * 2;
    /** It breaks out of the ground right after the altar has become one. */
    private static final int APPEARS = RiteState.JOINED + 8;
    private static final int BURST = 26;
    private static final int SETTLES = 12;
    /** So many strokes leave the ground at the same time, and so many joints they have. */
    private static final int STROKES = 20;
    private static final int JOINTS = 8;
    private static final int THREADS = 3;

    private final Boxes boxes;
    private final RiteState state;
    private final int[] ground;
    private final double time;
    private final Vec3 eye;
    /** Draws what is black. */
    private final boolean black;

    private RiteLine(Boxes boxes, RiteState state, int[] ground, double time, Vec3 eye, boolean black) {
        this.boxes = boxes;
        this.state = state;
        this.ground = ground;
        this.time = time;
        this.eye = eye;
        this.black = black;
    }

    /** @param ground how high the ground is below each part of the line */
    static void draw(Boxes boxes, RiteState state, int[] ground, double time, Vec3 eye, boolean black) {
        RiteLine line = new RiteLine(boxes, state, ground, time, eye, black);
        for (int part = 0; part < PARTS; part++) {
            line.drawPart(part);
        }
        for (int stroke = 0; stroke < STROKES; stroke++) {
            line.drawStroke(stroke);
        }
    }

    /** In which direction a part of the line is. */
    static double angle(double part) {
        return (part + 0.5) / PARTS * CIRCLE;
    }

    private static int sector(int part) {
        return part * RiteState.SECTORS / PARTS;
    }

    /** From -1 to 1. It stays for a moment and then leaps somewhere else. */
    private double leaping(int one, int other) {
        double lasts = 9 + 22 * BossEffects.scatter(one, other + 50);
        double clock = time / lasts + BossEffects.scatter(one, other + 60);
        int turn = (int) Math.floor(clock);
        double from = BossEffects.scatter(one * 3 + turn, other);
        double to = BossEffects.scatter(one * 3 + turn + 1, other);
        return 2 * (from + (to - from) * Boxes.eased((clock - turn) * lasts, 4)) - 1;
    }

    private void drawPart(int part) {
        double since = time - APPEARS - 7 * BossEffects.scatter(part, 1);
        int cleared = state.clearedAt(sector(part));
        double walked = cleared == 0 ? -1 : time - cleared;
        if (walked >= 0) {
            if (!black) {
                double width = 0.32 * Boxes.eased(walked, SETTLES);
                boxes.box(x(part, 0), 0.022, z(part, 0), Boxes.turned(angle(part), 0), CIRCLE * BossMoves.ARENA / PARTS * 1.02, 0.036, width).shining();
            }
            drawBurst(part, walked, 1.2 + 2.6 * BossEffects.scatter(part, 2));
        } else if (since < 0) {
            return;
        } else {
            double scale = BossEffects.scatter(part, 2);
            drawBurst(part, since, 2.5 + 10 * scale * scale);
        }
        double wild = walked < 0 ? Boxes.eased(since, 8) : 1 - Boxes.eased(walked, SETTLES);
        if (wild <= 0) {
            return;
        }
        if (black) {
            drawCrack(part, wild);
        } else {
            for (int thread = 0; thread < THREADS; thread++) {
                drawThread(part, thread, wild);
            }
        }
        if (walked < 0) {
            drawSplinter(part);
        }
    }

    private static double x(double part, double out) {
        return Math.sin(angle(part)) * (BossMoves.ARENA + out);
    }

    private static double z(double part, double out) {
        return Math.cos(angle(part)) * (BossMoves.ARENA + out);
    }

    /** The world is open there. */
    private void drawCrack(int part, double wild) {
        int next = (part + 1) % PARTS;
        double y = ground[part] + 0.014;
        double[] outer = {edge(part, 7), edge(next, 7)};
        double[] inner = {-edge(part, 8), -edge(next, 8)};
        corner(part - 0.5, inner[0] * wild, y);
        corner(part - 0.5, outer[0] * wild, y);
        corner(part + 0.5, outer[1] * wild, y);
        corner(part + 0.5, inner[1] * wild, y);
    }

    private double edge(int part, int side) {
        return 0.42 + 0.34 * leaping(part, side);
    }

    private void corner(double part, double out, double y) {
        boxes.corner(x(part, out), y, z(part, out), 0, 255);
    }

    /** The first one runs along the ground, the others leave it. They climb whatever stands in the way. */
    private void drawThread(int part, int thread, double wild) {
        int next = (part + 1) % PARTS;
        double[] from = joint(part, thread);
        double[] to = joint(next, thread);
        stroke(from, to, (thread == 0 ? 0.22 : 0.09) * wild);
    }

    private double[] joint(int part, int thread) {
        double out = (thread == 0 ? 0.22 : 0.95) * leaping(part, thread);
        double up = thread == 0 ? 0.1 : 0.75 + 0.65 * leaping(part, thread + 10);
        // It goes back and forth, so that it crosses itself.
        double along = part - 0.5 + (thread == 0 ? 0.4 : 2.2) * leaping(part, thread + 20);
        return new double[] {x(along, out), ground[part] + up, z(along, out)};
    }

    /** It breaks out of the ground, and settles. */
    private void drawBurst(int part, double age, double height) {
        if (age >= BURST || part % 4 == 0 != black) {
            return;
        }
        double top = height * Math.sin(Math.PI * Math.sqrt(age / BURST));
        double bottom = top * Boxes.eased(age - BURST / 2.0, BURST / 2.0);
        double out = 0.4 * (BossEffects.scatter(part, 3) - 0.5);
        double y = state.clearedAt(sector(part)) > 0 ? 0 : ground[part];
        stroke(new double[] {x(part, out), y + bottom, z(part, out)}, new double[] {x(part, out * 3), y + top, z(part, out * 3)}, 0.15 * (1 - age / BURST) + 0.03);
    }

    /** Whoever walks through it still has to see where they go. */
    private void stroke(double[] from, double[] to, double wide) {
        double away = Math.hypot(Math.hypot((from[0] + to[0]) / 2 - eye.x(), (from[2] + to[2]) / 2 - eye.z()), Math.max(0, Math.min(from[1], to[1]) - eye.y()));
        double width = wide * Boxes.eased(away - 0.8, 3);
        if (width > 0.005) {
            paint(boxes.stroke(from[0], from[1], from[2], to[0], to[1], to[2], width));
        }
    }

    private void paint(Boxes box) {
        if (black) {
            box.hole();
        } else {
            box.shining();
        }
    }

    /** Small pieces leave the line and do not come back. */
    private void drawSplinter(int part) {
        if (part % 5 == 0 != black) {
            return;
        }
        double lasts = 36 + 50 * BossEffects.scatter(part, 21);
        double clock = (time - APPEARS) / lasts - BossEffects.scatter(part, 22);
        int turn = (int) Math.floor(clock);
        double way = clock - turn;
        if (turn < 0) {
            return;
        }
        double out = 1.4 * (BossEffects.scatter(part, turn + 23) - 0.5);
        double size = (0.09 + 0.15 * BossEffects.scatter(part, turn + 24)) * Math.min(1, way * 8) * (1 - way);
        double tall = BossEffects.scatter(part, turn + 25) < 0.4 ? 4 : 1;
        double high = 2.5 + 5 * BossEffects.scatter(part, turn + 26);
        double sideways = part + 1.5 * Math.sin(way * 9 + part);
        paint(boxes.box(x(sideways, out), ground[part] + 0.1 + way * way * high, z(sideways, out), Boxes.turned(way * 5 + part, tall > 1 ? way : way * 7), size, size * tall, size));
    }

    /** Now here, now there a crooked stroke shoots up from the line, as if someone tried to draw something and gave up. */
    private void drawStroke(int stroke) {
        double lasts = 26 + 26 * BossEffects.scatter(stroke, 31);
        double clock = (time - APPEARS - BURST / 2.0) / lasts - BossEffects.scatter(stroke, 32);
        int turn = (int) Math.floor(clock);
        if (turn < 0 || (stroke + turn) % 4 == 0 != black) {
            return;
        }
        int part = (int) ((stroke + BossEffects.scatter(stroke, turn + 33)) * PARTS / STROKES);
        if (state.clearedAt(sector(part)) > 0) {
            return;
        }
        double age = (clock - turn) * lasts;
        double height = 6 + 8 * BossEffects.scatter(stroke, turn + 34);
        double top = Boxes.eased(age, 7) * JOINTS;
        double bottom = Boxes.eased(age - 13, 11) * JOINTS;
        // It trembles, a few times each second.
        int shaken = (int) (time / 3);
        double[] before = null;
        for (int joint = 0; joint <= JOINTS; joint++) {
            double at = Math.max(bottom, Math.min(top, joint));
            int lower = (int) Math.min(JOINTS - 1, Math.floor(at));
            double part2 = at - lower;
            double[] here = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                here[axis] = bend(stroke, turn, shaken, lower, axis) * (1 - part2) + bend(stroke, turn, shaken, lower + 1, axis) * part2;
            }
            here[0] += x(part, 0);
            here[1] = ground[part] + height * at / JOINTS;
            here[2] += z(part, 0);
            if (before != null && here[1] - before[1] > 0.01) {
                stroke(before, here, 0.24 - 0.15 * joint / JOINTS);
            }
            before = here;
        }
    }

    private static double bend(int stroke, int turn, int shaken, int joint, int axis) {
        int which = stroke * 100 + joint * 3 + axis;
        return joint == 0 ? 0 : 1.7 * (BossEffects.scatter(which, turn + 35) - 0.5) + 0.3 * (BossEffects.scatter(which, shaken) - 0.5);
    }
}
