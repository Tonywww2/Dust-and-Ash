package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.ray.NeutronRayEntity;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A golden ray with a bright core along its way, which starts at (0, 0, 0). Thicker pieces run along it, so that it can be seen which way
 * the neutrons fly.
 */
record NeutronRayShape(List<Vec3> way, float time, double width) implements WorldShape {
    private static final int SIDES = 4;
    /** From the inside out: how wide in percent, and the colour. */
    private static final int[][] LAYERS = {{30, 255, 246, 214, 235}, {62, 242, 213, 116, 120}, {100, 189, 138, 44, 70}};
    /** The longest piece in blocks. */
    private static final double PIECE = 2;
    /** Blocks between two thick pieces, and how many blocks they move in a tick. */
    private static final double WAVE = 5;
    private static final double SPEED = 1.7;
    private static final double GUN_WIDTH = 0.05;
    private static final double DEATH_RAY_WIDTH = 0.16;
    /** How far in front of the eyes the gun ends, as its owner sees it and as others do. */
    private static final double OWN_MUZZLE = 0.9;
    private static final double MUZZLE = 1.1;
    /** After how many blocks the ray of a gun flies where its owner looks. */
    private static final double MERGE = 8;

    static NeutronRayShape of(NeutronRayEntity ray, float partialTick) {
        List<Vec3> way = ray.way(partialTick);
        Vec3 middle = ray.getPosition(partialTick);
        LivingEntity owner = ray.owner();
        if (owner != null) {
            boolean own = PlatformView.isThroughEyesOf(owner);
            way = fromMuzzle(way, own ? OWN_MUZZLE : MUZZLE, muzzle(owner, own, partialTick));
        }
        return new NeutronRayShape(way.stream().map(point -> point.subtract(middle)).toList(), ray.tickCount + partialTick,
            ray.isOfGun() ? GUN_WIDTH : DEATH_RAY_WIDTH);
    }

    /** From the middle of the view to where the gun ends in the hand that holds it. Others see both arms stretched out. */
    private static Vec3 muzzle(LivingEntity owner, boolean own, float partialTick) {
        Vec3 view = owner.getViewVector(partialTick);
        Vec3 up = owner.getUpVector(partialTick);
        boolean right = (owner.getMainArm() == HumanoidArm.RIGHT) == (owner.getUsedItemHand() == InteractionHand.MAIN_HAND);
        Vec3 side = view.cross(up).normalize().scale(right ? 1 : -1);
        return own ? side.scale(0.32).add(up.scale(-0.23)) : side.scale(0.12).add(0, -0.3, 0);
    }

    /** The way without its first {@code distance} blocks. It starts beside where it was, and after a few blocks it is the same way. */
    private static List<Vec3> fromMuzzle(List<Vec3> way, double distance, Vec3 aside) {
        List<Vec3> points = new ArrayList<>();
        double passed = 0;
        for (int index = 1; index < way.size(); index++) {
            Vec3 from = way.get(index - 1);
            Vec3 to = way.get(index);
            double length = to.distanceTo(from);
            for (double mark : new double[]{distance, distance + MERGE}) {
                if (mark >= passed && mark < passed + length) {
                    points.add(beside(from.lerp(to, (mark - passed) / length), mark - distance, aside));
                }
            }
            passed += length;
            if (passed > distance) {
                points.add(beside(to, passed - distance, aside));
            }
        }
        return rounded(points);
    }

    /** Cuts the corners of a way that bends. */
    private static List<Vec3> rounded(List<Vec3> way) {
        if (way.size() < 4) {
            return way;
        }
        List<Vec3> points = new ArrayList<>();
        points.add(way.get(0));
        for (int index = 1; index < way.size() - 1; index++) {
            points.add(way.get(index).lerp(way.get(index - 1), 0.25));
            points.add(way.get(index).lerp(way.get(index + 1), 0.25));
        }
        points.add(way.get(way.size() - 1));
        return points;
    }

    private static Vec3 beside(Vec3 point, double passed, Vec3 aside) {
        return point.add(aside.scale(Math.max(0, 1 - passed / MERGE)));
    }

    @Override
    public Mode mode() {
        return Mode.GLOWING_QUADS;
    }

    @Override
    public void draw(Vertices vertices) {
        double passed = 0;
        for (int index = 1; index < way.size(); index++) {
            Vec3 from = way.get(index - 1);
            Vec3 way = this.way.get(index).subtract(from);
            double length = way.length();
            if (length < 1.0E-4) {
                continue;
            }
            Vec3 direction = way.scale(1 / length);
            Vec3 side = direction.cross(Math.abs(direction.y()) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
            Vec3 up = side.cross(direction);
            int pieces = (int) Math.ceil(length / PIECE);
            for (int piece = 0; piece < pieces; piece++) {
                double start = length * piece / pieces;
                double end = length * (piece + 1) / pieces;
                piece(vertices, from.add(direction.scale(start)), from.add(direction.scale(end)), side, up, width(passed + start), width(passed + end));
            }
            passed += length;
        }
    }

    private double width(double distance) {
        double phase = (distance - time * SPEED) / WAVE;
        return width * (0.8 + 0.35 * Math.pow(Math.sin(phase * Math.PI), 4));
    }

    /** A four-sided beam that gets from one width to the other. */
    private static void piece(Vertices vertices, Vec3 from, Vec3 to, Vec3 side, Vec3 up, double fromWidth, double toWidth) {
        for (int[] layer : LAYERS) {
            for (int corner = 0; corner < SIDES; corner++) {
                Vec3 first = corner(side, up, corner, layer[0] / 100D);
                Vec3 second = corner(side, up, corner + 1, layer[0] / 100D);
                vertex(vertices, from.add(first.scale(fromWidth)), layer);
                vertex(vertices, to.add(first.scale(toWidth)), layer);
                vertex(vertices, to.add(second.scale(toWidth)), layer);
                vertex(vertices, from.add(second.scale(fromWidth)), layer);
            }
        }
    }

    private static Vec3 corner(Vec3 side, Vec3 up, int corner, double radius) {
        double angle = 2 * Math.PI * corner / SIDES;
        return side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
    }

    private static void vertex(Vertices vertices, Vec3 at, int[] layer) {
        vertices.quad((float) at.x(), (float) at.y(), (float) at.z(), layer[1], layer[2], layer[3], layer[4]);
    }
}
