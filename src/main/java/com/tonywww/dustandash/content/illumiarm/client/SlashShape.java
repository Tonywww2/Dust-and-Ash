package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.client.LightShapes.Edge;
import com.tonywww.dustandash.content.illumiarm.combat.LightPath;
import com.tonywww.dustandash.content.illumiarm.combat.SlashEntity;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The trail that a blade of light leaves in the air. */
record SlashShape(SlashEntity.Kind kind, Vec3 middle, Vec3 look, double reach, int sides, double age, int first, int second) implements WorldShape {
    private static final double SWEEP = Math.toRadians(150);
    private static final double SIDE = Math.toRadians(60);
    /** How much a swing to one side goes down on its way. */
    private static final double SLANT = 0.35;
    /** The part of its time in which the blade moves; after that its trail fades. */
    private static final double MOVES = 0.45;

    static SlashShape of(SlashEntity slash, float partialTick) {
        Parts parts = Parts.received();
        Loadout loadout = Loadout.of(slash.illumiarm(), parts);
        Player owner = slash.owner();
        Vec3 here = slash.getPosition(partialTick);
        Vec3 middle = owner == null ? new Vec3(0, 1.2, 0) : owner.getPosition(partialTick).subtract(here).add(0, owner.getBbHeight() * 0.65, 0);
        boolean isSkill = slash.kind() == SlashEntity.Kind.THRUST || slash.kind() == SlashEntity.Kind.CIRCLE;
        int color = loadout == null ? Loadout.PLAIN_LIGHT : loadout.color(parts, isSkill);
        return new SlashShape(slash.kind(), middle, Vec3.directionFromRotation(slash.pitch(), slash.yaw()), slash.reach(), slash.sides(),
            Math.min(1, (slash.tickCount + partialTick) / slash.life()), color, loadout == null ? color : loadout.color(parts, true));
    }

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        double moved = Math.min(1, age / MOVES);
        double fade = 1 - Math.max(0, (age - MOVES) / (1 - MOVES));
        Vec3 up = LightPath.up(look);
        Vec3 right = look.cross(up);
        switch (kind) {
            case RIGHT, LEFT, LAST -> {
                swing(vertices, look, right, up, moved, fade);
                for (int side = 1; side <= sides; side++) {
                    for (int direction = -1; direction <= 1; direction += 2) {
                        double turn = direction * side * SIDE;
                        swing(vertices, look.scale(Math.cos(turn)).add(right.scale(Math.sin(turn))), right.scale(Math.cos(turn)).subtract(look.scale(Math.sin(turn))), up,
                            moved, fade * 0.6);
                    }
                }
            }
            case THRUST -> {
                Vec3 end = middle.add(look.scale(reach * moved));
                Vec3 start = middle.add(look.scale(reach * Math.max(0, moved * 1.6 - 0.9)));
                LightShapes.tube(vertices, start, end, 0.02, 0.16, age * 6, LightShapes.WHITE, 0, (int) (230 * fade));
                LightShapes.tube(vertices, start, end, 0.05, 0.42, -age * 6, first, 0, (int) (150 * fade));
                LightShapes.tube(vertices, end, end.add(look.scale(0.9)), 0.42, 0, -age * 6, second, (int) (150 * fade), 0);
            }
            case CIRCLE -> {
                double angle = age * Math.PI * 2;
                Vec3 east = new Vec3(1, 0, 0);
                Vec3 south = new Vec3(0, 0, 1);
                LightShapes.sweep(vertices, middle, east, south, angle, angle + Math.PI * 1.9, edge(), 0, fade);
                LightShapes.arc(vertices, middle.add(0, -0.4, 0), east, south, reach * 0.6, reach * 0.9, -angle, -angle + Math.PI * 1.6, second, 0, (int) (140 * fade));
            }
        }
    }

    /** Across the trail, from the inside out: one colour, the other, and white where the blade is sharp. */
    private List<Edge> edge() {
        return List.of(new Edge(reach * 0.38, second, 0), new Edge(reach * 0.62, second, 110), new Edge(reach * 0.86, first, 190),
            new Edge(reach * 0.95, LightShapes.WHITE, 255), new Edge(reach * 0.985, first, 220), new Edge(reach, first, 0));
    }

    /** A part of a circle in front, of which the blade has gone as far as {@code moved} says. */
    private void swing(Vertices vertices, Vec3 ahead, Vec3 right, Vec3 up, double moved, double fade) {
        Vec3 aside = switch (kind) {
            case LEFT -> right.scale(-1).add(up.scale(SLANT)).normalize();
            case LAST -> up;
            default -> right.add(up.scale(SLANT)).normalize();
        };
        // An angle of 90 degrees is ahead.
        double from = Math.PI / 2 - SWEEP / 2;
        double to = from + SWEEP * moved;
        double tail = Math.max(from, to - SWEEP * 0.9);
        LightShapes.sweep(vertices, middle, aside, ahead, tail, to, edge(), 0, fade);
    }
}
