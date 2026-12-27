package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.content.illumiarm.client.LightShapes.Edge;
import com.tonywww.dustandash.content.illumiarm.petal.LightFieldEntity;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Light in a place, see {@link LightFieldEntity.Kind}. */
record LightFieldShape(LightFieldEntity.Kind kind, double radius, double time, double age, int color, int seed) implements WorldShape {
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final double ROUND = Math.PI * 2;
    /** So far above the ground that they do not flicker. */
    private static final double GROUND = 0.06;
    /** And so far above each other. */
    private static final double LAYER = 0.02;

    static LightFieldShape of(LightFieldEntity field, float partialTick) {
        double time = field.tickCount + partialTick;
        return new LightFieldShape(field.kind(), field.radius(), time, Math.min(1, time / field.life()), field.color(), field.getId());
    }

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        double fade = 1 - age;
        switch (kind) {
            case RING -> {
                double now = radius * (1 - fade * fade);
                Vec3 middle = new Vec3(0, 0.6, 0);
                LightShapes.sweep(vertices, middle, EAST, SOUTH, 0, ROUND, List.of(new Edge(now * 0.6, color, 0), new Edge(now * 0.86, color, 140),
                    new Edge(now * 0.95, LightShapes.WHITE, 230), new Edge(now, color, 200)), fade, fade);
                wall(vertices, now, 0.3, 0.6 + 0.8 * fade, 130 * fade);
            }
            case BURST -> {
                double now = radius * (1 - fade * fade * fade);
                Vec3 middle = new Vec3(0, 1, 0);
                for (int turn = 0; turn < 3; turn++) {
                    double angle = turn * Math.PI / 3 + seed;
                    Vec3 side = LightShapes.around(EAST, SOUTH, angle);
                    LightShapes.arc(vertices, middle, side, UP, now * 0.55, now, 0, ROUND, color, (int) (170 * fade), (int) (170 * fade));
                }
                LightShapes.gem(vertices, middle, now * 0.5, time * 0.4, LightShapes.WHITE, (int) (140 * fade));
            }
            case WHIRL -> {
                double bright = Math.min(1, fade * 4) * Math.min(1, time / 4);
                for (int strand = 0; strand < 4; strand++) {
                    for (int height = 0; height < 5; height++) {
                        double wide = radius * (0.25 + 0.16 * height);
                        double angle = -time * (0.5 - height * 0.05) + strand * Math.PI / 2 + height * 0.7;
                        LightShapes.arc(vertices, new Vec3(0, 0.2 + height * 0.55, 0), EAST, SOUTH, wide * 0.7, wide, angle, angle + 1.2, color, (int) (180 * bright), 0);
                    }
                }
            }
            case FALLING -> {
                // Beams from the sky, one after the other, around the place where they fall.
                double fall = Math.min(1, age * 2);
                double bright = age < 0.5 ? 1 : 2 - age * 2;
                for (int beam = 0; beam < 6; beam++) {
                    double angle = seed + beam * ROUND / 6;
                    Vec3 foot = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(radius * (beam % 2 == 0 ? 0.75 : 0.35));
                    Vec3 head = foot.add(Math.cos(angle) * 0.6, 9, Math.sin(angle) * 0.6);
                    Vec3 tip = head.lerp(foot, fall);
                    LightShapes.tube(vertices, head, tip, 0.02, 0.1, 0, LightShapes.WHITE, 0, (int) (230 * bright));
                    LightShapes.tube(vertices, head, tip, 0.05, 0.26, 0, color, 0, (int) (150 * bright));
                }
                flat(vertices, new Vec3(0, GROUND, 0), radius * 0.5 * fall, radius * fall, color, 150 * bright);
            }
            case HEALING -> {
                double bright = Math.min(1, fade * 4) * Math.min(1, time / 6);
                flat(vertices, new Vec3(0, GROUND, 0), radius * 0.8, radius, color, 170 * bright);
                flat(vertices, new Vec3(0, GROUND + LAYER, 0), 0, radius * (0.5 + 0.4 * (time % 20) / 20), color, 110 * bright * (1 - time % 20 / 20));
                for (int mote = 0; mote < 10; mote++) {
                    double angle = mote * 2.4 + seed;
                    double height = (time * 0.05 + mote * 0.37) % 1.6;
                    double away = radius * (0.2 + 0.75 * ((mote * 0.618) % 1));
                    LightShapes.gem(vertices, new Vec3(Math.cos(angle) * away, 0.1 + height, Math.sin(angle) * away), 0.05, time * 0.2 + mote, color,
                        (int) (220 * bright * (1 - height / 1.6)));
                }
            }
            case SCORCH -> {
                double bright = Math.min(1, fade * 4) * Math.min(1, time / 4);
                double pulse = 0.75 + 0.25 * Math.sin(time * 0.6);
                flat(vertices, new Vec3(0, GROUND, 0), 0, radius, color, 150 * bright * pulse);
                flat(vertices, new Vec3(0, GROUND + LAYER, 0), radius * 0.88, radius, LightShapes.WHITE, 90 * bright);
                for (int flame = 0; flame < 14; flame++) {
                    double angle = flame * 2.4 + seed;
                    double away = radius * Math.sqrt((flame * 0.618 + seed * 0.1) % 1);
                    double height = 0.25 + 0.35 * Math.abs(Math.sin(time * 0.35 + flame * 1.7));
                    Vec3 foot = new Vec3(Math.cos(angle) * away, GROUND, Math.sin(angle) * away);
                    LightShapes.tube(vertices, foot, foot.add(0, height, 0), 0.12, 0, time * 0.1 + flame, color, (int) (190 * bright), 0);
                }
            }
        }
    }

    private static void flat(Vertices vertices, Vec3 middle, double inner, double outer, int color, double alpha) {
        LightShapes.arc(vertices, middle, EAST, SOUTH, inner, outer, 0, ROUND, color, (int) alpha, (int) alpha);
    }

    /** Around everything, bright at its foot. */
    private void wall(Vertices vertices, double wide, double from, double height, double alpha) {
        int pieces = 40;
        for (int index = 0; index < pieces; index++) {
            Vec3 first = LightShapes.around(EAST, SOUTH, ROUND * index / pieces).scale(wide).add(0, from, 0);
            Vec3 second = LightShapes.around(EAST, SOUTH, ROUND * (index + 1) / pieces).scale(wide).add(0, from, 0);
            LightShapes.quad(vertices, first, first.add(0, height, 0), second.add(0, height, 0), second, color, (int) alpha, 0, 0, (int) alpha);
        }
    }
}
