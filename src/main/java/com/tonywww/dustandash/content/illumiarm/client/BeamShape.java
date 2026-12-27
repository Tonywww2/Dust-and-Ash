package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.combat.BeamEntity;
import com.tonywww.dustandash.content.illumiarm.combat.LightPath;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Beams of light from the end of an Illumiarm to wherever they get. All places are seen from the entity. */
record BeamShape(Vec3 start, List<Vec3> ends, double radius, double grows, double strength, double time, int first, int second) implements WorldShape {
    private static final BeamShape NOTHING = new BeamShape(Vec3.ZERO, List.of(), 0, 0, 0, 0, 0, 0);
    /** From the eyes to where the light comes out: towards the hand, up and ahead. Whoever holds the staff sees it elsewhere than the others. */
    private static final Vec3 TIP = new Vec3(0.36, -0.4, 1.1);
    private static final Vec3 TIP_BEFORE_THE_EYES = new Vec3(0.27, 0.2, 0.9);
    private static final double TURNS = 0.35;
    /** From the inside out: how wide, how white and how bright. */
    private static final double[][] LAYERS = {{0.35, 0.85, 1}, {0.7, 0.35, 0.55}, {1.25, 0, 0.28}};
    private static final int KNOTS = 3;
    /** How far from the staff it has its full width: at once, and more slowly if it is wide, so that it does not fill the view of whoever holds it. */
    private static final double GROWS = 0.6;
    private static final double GROWS_WIDE = 2;
    private static final double GROWS_BEFORE_THE_EYES = 9;
    private static final double THIN = 0.03;
    /** How wide the rings are that run along it. */
    private static final double RING = 0.05;
    /** How bright a bloom is for whoever holds it. */
    private static final double SEE_THROUGH = 0.5;

    static BeamShape of(BeamEntity beam, float partialTick) {
        Player owner = beam.owner();
        if (owner == null) {
            return NOTHING;
        }
        Vec3 here = beam.getPosition(partialTick);
        Vec3 eye = owner.getEyePosition(partialTick);
        Vec3 look = owner.getViewVector(partialTick);
        Vec3 up = LightPath.up(look);
        LightPath.Shot shot = beam.shot();
        List<Vec3> ends = LightPath.beams(owner, eye, look, shot).stream().map(one -> one.end().subtract(here)).toList();
        // Seen from the eyes that beam itself would hide what it hits.
        boolean isMine = owner == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 tip = isMine ? TIP_BEFORE_THE_EYES : TIP;
        Vec3 start = eye.subtract(here).add(look.cross(up).scale(owner.getMainArm() == HumanoidArm.RIGHT ? tip.x() : -tip.x())).add(up.scale(tip.y())).add(look.scale(tip.z()));
        double age = beam.tickCount + partialTick;
        double strength = switch (beam.kind()) {
            case ATTACK -> Math.min(1, age / 2) * Math.max(0, Math.min(1, beam.left(partialTick) / 4));
            case SKILL -> Math.max(0, Math.min(1, beam.left(partialTick) / 10));
            case BLOOM -> (isMine ? SEE_THROUGH : 1) * Math.min(1, age / 4) * Math.max(0, Math.min(1, beam.left(partialTick) / 6));
        };
        double radius = switch (beam.kind()) {
            case ATTACK -> 0.05 + 0.008 * Math.sin(age * 1.3);
            case SKILL -> 0.05 + shot.width() * 0.45 * strength;
            case BLOOM -> shot.width() * (0.75 + 0.05 * Math.sin(age * 1.1));
        };
        Parts parts = Parts.received();
        Loadout loadout = Loadout.of(beam.illumiarm(), parts);
        boolean isSkill = beam.kind() != BeamEntity.Kind.ATTACK;
        int color = loadout == null ? Loadout.PLAIN_LIGHT : loadout.color(parts, isSkill);
        return new BeamShape(start, ends, radius, beam.kind() != BeamEntity.Kind.BLOOM ? GROWS : isMine ? GROWS_BEFORE_THE_EYES : GROWS_WIDE, strength, age, color, loadout == null ? color : loadout.color(parts, true));
    }

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        if (strength <= 0) {
            return;
        }
        for (Vec3 end : ends) {
            Vec3 way = end.subtract(start);
            double length = way.length();
            Vec3 wide = start.add(way.scale(grown(length)));
            for (double[] layer : LAYERS) {
                int alpha = (int) (255 * layer[2] * strength);
                double wideness = radius * layer[0];
                LightShapes.tube(vertices, start, wide, Math.min(THIN, radius * 0.4) * layer[0], wideness, time * TURNS, ClientLight.mixed(first, LightShapes.WHITE, layer[1]), alpha, alpha);
                LightShapes.tube(vertices, wide, end, wideness, wideness * 0.8, time * TURNS, ClientLight.mixed(second, LightShapes.WHITE, layer[1]), alpha, (int) (alpha * 0.8));
            }
            Vec3 direction = length < 1.0E-3 ? new Vec3(0, 1, 0) : way.scale(1 / length);
            Vec3 side = LightShapes.aside(direction);
            Vec3 up = side.cross(direction);
            // Rings that run along it, and a flash where it ends.
            for (int knot = 0; knot < KNOTS; knot++) {
                double at = (time * 0.08 + (double) knot / KNOTS) % 1;
                double around = radius * Math.min(1, at / grown(length));
                LightShapes.arc(vertices, start.add(way.scale(at)), side, up, around * 1.2, around * 1.4 + RING, 0, Math.PI * 2, second, (int) (120 * strength), (int) (120 * strength));
            }
            LightShapes.gem(vertices, end, radius * 1.4 + 0.08, time * 0.5, second, (int) (150 * strength));
            LightShapes.gem(vertices, end, radius * 0.8 + 0.04, -time * 0.5, LightShapes.WHITE, (int) (220 * strength));
        }
    }

    /** The part of the way on which it widens. */
    private double grown(double length) {
        return Math.min(1, grows / Math.max(grows, length));
    }
}
