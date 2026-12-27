package com.tonywww.dustandash.content.illumiarm.client;

import com.tonywww.dustandash.platform.client.WorldShape.Vertices;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What all shapes of light are put together from. Every quad is seen from both sides. */
final class LightShapes {
    static final int WHITE = 0xFFFFFF;
    private static final int SIDES = 6;
    private static final int SIDES_IF_WIDE = 16;
    private static final double WIDE = 0.25;

    /** A line of a {@link #sweep}: how far from the middle it is, and what it looks like there, with {@code alpha} from 0 to 255. */
    record Edge(double radius, int color, double alpha) {
    }

    private LightShapes() {
    }

    /** One quad; {@code alphas} are those of its corners, from 0 to 255. */
    static void quad(Vertices vertices, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, int alphaA, int alphaB, int alphaC, int alphaD) {
        vertex(vertices, a, color, alphaA);
        vertex(vertices, b, color, alphaB);
        vertex(vertices, c, color, alphaC);
        vertex(vertices, d, color, alphaD);
        vertex(vertices, d, color, alphaD);
        vertex(vertices, c, color, alphaC);
        vertex(vertices, b, color, alphaB);
        vertex(vertices, a, color, alphaA);
    }

    private static void vertex(Vertices vertices, Vec3 at, int color, int alpha) {
        vertices.quad((float) at.x(), (float) at.y(), (float) at.z(), color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, Math.max(0, Math.min(255, alpha)));
    }

    /** At a right angle to a direction. */
    static Vec3 aside(Vec3 direction) {
        return direction.cross(Math.abs(direction.y()) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
    }

    /** A tube from one place to another, whose radius and brightness change on the way. */
    static void tube(Vertices vertices, Vec3 from, Vec3 to, double fromRadius, double toRadius, double turn, int color, int fromAlpha, int toAlpha) {
        Vec3 way = to.subtract(from);
        if (way.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 direction = way.normalize();
        Vec3 side = aside(direction);
        Vec3 up = side.cross(direction);
        int sides = Math.max(fromRadius, toRadius) > WIDE ? SIDES_IF_WIDE : SIDES;
        for (int index = 0; index < sides; index++) {
            Vec3 first = around(side, up, turn + Math.PI * 2 * index / sides);
            Vec3 second = around(side, up, turn + Math.PI * 2 * (index + 1) / sides);
            quad(vertices, from.add(first.scale(fromRadius)), to.add(first.scale(toRadius)), to.add(second.scale(toRadius)), from.add(second.scale(fromRadius)),
                color, fromAlpha, toAlpha, toAlpha, fromAlpha);
        }
    }

    static Vec3 around(Vec3 side, Vec3 up, double angle) {
        return side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
    }

    /**
     * A piece of a ring around {@code middle} in the plane of {@code side} and {@code up}, from one angle to another. It is brightest at its
     * outer edge and towards its end.
     */
    static void arc(Vertices vertices, Vec3 middle, Vec3 side, Vec3 up, double inner, double outer, double from, double to, int color, int fromAlpha, int toAlpha) {
        sweep(vertices, middle, side, up, from, to, List.of(new Edge(inner, color, 0), new Edge(outer, color, 1)), fromAlpha, toAlpha);
    }

    /**
     * The same with as many colours as there are edges, from the inside out, that flow into each other. Several arcs in one plane would
     * flicker instead. The alpha of each edge is multiplied by a factor that goes from {@code fromFactor} to {@code toFactor}.
     */
    static void sweep(Vertices vertices, Vec3 middle, Vec3 side, Vec3 up, double from, double to, List<Edge> edges, double fromFactor, double toFactor) {
        int pieces = Math.max(4, (int) Math.ceil(Math.abs(to - from) / Math.PI * 24));
        for (int index = 0; index < pieces; index++) {
            double first = (double) index / pieces;
            double second = (double) (index + 1) / pieces;
            Vec3 start = around(side, up, from + (to - from) * first);
            Vec3 end = around(side, up, from + (to - from) * second);
            double startFactor = fromFactor + (toFactor - fromFactor) * first;
            double endFactor = fromFactor + (toFactor - fromFactor) * second;
            for (int edge = 1; edge < edges.size(); edge++) {
                Edge inner = edges.get(edge - 1);
                Edge outer = edges.get(edge);
                Vec3[] corners = {middle.add(start.scale(inner.radius())), middle.add(start.scale(outer.radius())),
                    middle.add(end.scale(outer.radius())), middle.add(end.scale(inner.radius()))};
                int[] colors = {inner.color(), outer.color(), outer.color(), inner.color()};
                double[] alphas = {inner.alpha() * startFactor, outer.alpha() * startFactor, outer.alpha() * endFactor, inner.alpha() * endFactor};
                for (int corner = 0; corner < 8; corner++) {
                    // The second time around for the other side.
                    int at = corner < 4 ? corner : 7 - corner;
                    vertex(vertices, corners[at], colors[at], (int) alphas[at]);
                }
            }
        }
    }

    /** A small thing with eight sides. */
    static void gem(Vertices vertices, Vec3 middle, double radius, double turn, int color, int alpha) {
        Vec3 up = new Vec3(0, radius * 1.4, 0);
        for (int index = 0; index < 4; index++) {
            Vec3 first = new Vec3(Math.cos(turn + index * Math.PI / 2) * radius, 0, Math.sin(turn + index * Math.PI / 2) * radius);
            Vec3 second = new Vec3(Math.cos(turn + (index + 1) * Math.PI / 2) * radius, 0, Math.sin(turn + (index + 1) * Math.PI / 2) * radius);
            quad(vertices, middle.add(first), middle.add(up), middle.add(up), middle.add(second), color, alpha, alpha, alpha, alpha);
            quad(vertices, middle.add(first), middle.subtract(up), middle.subtract(up), middle.add(second), color, alpha, alpha, alpha, alpha);
        }
    }
}
