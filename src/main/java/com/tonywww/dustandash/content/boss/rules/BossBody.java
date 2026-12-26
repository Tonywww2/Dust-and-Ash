package com.tonywww.dustandash.content.boss.rules;

import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossForms.Look;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static com.tonywww.dustandash.content.boss.rules.BossForms.clamp;
import static com.tonywww.dustandash.content.boss.rules.BossForms.scatter;

/**
 * The body of the boss is disorder: it never has the same form twice. All of it is one line that wanders about at random. In the
 * first phase there is only the line; in the second, what it encloses closes up into a surface; in the third it also wanders
 * forward and back and has a thickness. Between two moves a part of the line goes another way.
 *
 * <p>How its opponents fight does not give it a form, only a direction in which it goes wild, see {@link Drift}.
 */
public final class BossBody {
    /** Bodies stay within this height and this far to either side. */
    private static final int TOP = 23;
    private static final int SIDE = 17;
    /** The distance between two blocks of the line. */
    private static final double STRIDE = 0.92;
    /** Faces that lie over each other are at least this far apart, so that they do not flicker. */
    static final double APART = 0.005;
    private static final int BODIES = 64;
    private static final Map<Shape, BossBody> GROWN = Collections.synchronizedMap(new LinkedHashMap<>(BODIES, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Shape, BossBody> eldest) {
            return size() > BODIES;
        }
    });

    /**
     * Where the disorder leans to: nowhere, or to one of the five elements, whose blocks then prevail. Everything here is only a
     * range that a body is drawn from.
     */
    public enum Drift {
        /** No direction. */
        WANDER(0, 0, 0, 7, 12, 8, 16, 0.1, 0.22, 0, 0.5, 0.5, 4, 0, 95),
        /** Wood, far up and out, in wide loops: against those who stay away. */
        REACH(0, 1, 2, 9, 14, 15, 20, 0.04, 0.09, -0.2, 0.4, 0.35, 3, 0, 105, Look.LOG, Look.PLANKS, Look.LEAVES),
        /** Metal, tight around its foot and full of spikes: against those who strike it blow upon blow. */
        BRISTLE(0, 0, 1, 3.5, 5, 9, 12, 0.18, 0.3, 0, 0.4, 0.9, 30, 0.08, 75, Look.IRON, Look.CUT_STONE),
        /** Water, all over the ground: against those who run. */
        SPRAWL(0, 2, 1, 13, 16, 4, 8, 0.05, 0.15, -0.2, 0.5, 0.35, 5, 0, 115, Look.ICE, Look.PRISMARINE),
        /** Earth, clenched into one heavy lump: against those who take every blow. */
        CLUMP(-1, 1, 0, 5, 7, 10, 14, 0.22, 0.34, 0.6, 1.3, 1, 2, 0, 90, Look.DIRT, Look.TERRACOTTA),
        /** Fire, a flame on a thin foot: against those who stay in the air. */
        RISE(0, 0, 1, 2.2, 3.2, 17, 21, 0.1, 0.2, 0.1, 0.8, 0.9, 3, 0, 105, Look.BRICKS, Look.MAGMA);

        /** Steps on the scales of {@link BossAdaptation}. */
        final int tempo;
        final int range;
        final int chase;
        private final double leastWidth;
        private final double mostWidth;
        private final double leastHeight;
        private final double mostHeight;
        private final double leastCurl;
        private final double mostCurl;
        private final double leastThickness;
        private final double mostThickness;
        /** How many of its loops close up, as a part of 1. */
        private final double closed;
        private final int spikes;
        /** How often the line darts out and back. */
        private final double darts;
        private final int length;
        private final Look[] looks;

        Drift(int tempo, int range, int chase, double leastWidth, double mostWidth, double leastHeight, double mostHeight, double leastCurl,
              double mostCurl, double leastThickness, double mostThickness, double closed, int spikes, double darts, int length, Look... looks) {
            this.tempo = tempo;
            this.range = range;
            this.chase = chase;
            this.leastWidth = leastWidth;
            this.mostWidth = mostWidth;
            this.leastHeight = leastHeight;
            this.mostHeight = mostHeight;
            this.leastCurl = leastCurl;
            this.mostCurl = mostCurl;
            this.leastThickness = leastThickness;
            this.mostThickness = mostThickness;
            this.closed = closed;
            this.spikes = spikes;
            this.darts = darts;
            this.length = length;
            this.looks = looks;
        }

        /** The look of one of its blocks, always the same for the same numbers. Most are of its element. */
        Look look(double a, double b, double c) {
            if (looks.length == 0 || scatter(b, c, a + 17) > 0.6) return BossForms.look(a, b, c);
            return looks[(int) (scatter(c, a, b + 23) * looks.length)];
        }

        /** What stands for a kind of block in things that are not its body. */
        Look tinted(Look look, double paint) {
            return looks.length > 0 && BossForms.isPlain(look) ? look(look.ordinal(), paint, 1) : look;
        }
    }

    /**
     * All it takes to grow a body, so that server and client grow the same one: its drift, its colours, and a seed for each
     * strand of the line, one after the other from the foot.
     */
    public record Shape(Drift drift, int paint, List<Integer> strands) {
        private static final int STRANDS = 5;

        public Shape {
            strands = List.copyOf(strands);
        }

        public static Shape random(Drift drift, Random random) {
            List<Integer> strands = new ArrayList<>();
            for (int i = 0; i < STRANDS; i++) strands.add(random.nextInt());
            return new Shape(drift, random.nextInt(1000), strands);
        }

        /** Two strands go another way, and take along whatever grows from them. Rarely all of it changes. */
        public Shape twisted(Random random) {
            List<Integer> strands = new ArrayList<>(this.strands);
            for (int i = 0; i < 2; i++) strands.set(random.nextInt(5) == 0 ? 0 : 1 + random.nextInt(STRANDS - 1), random.nextInt());
            return new Shape(drift, paint, strands);
        }
    }

    /** A point of the line and how thick the body is there. */
    private record Point(double u, double y, double n, double thickness) {
    }

    /** A place on the grid. */
    private record Place(int u, int y, int n) {
        private static Place at(double u, double y, double n) {
            return new Place((int) Math.floor(u), (int) Math.floor(y), (int) Math.round(n));
        }

        private Place moved(int du, int dy, int dn) {
            return new Place(u + du, y + dy, n + dn);
        }

        private boolean isAllowed() {
            return y >= 0 && y < TOP && u >= -SIDE && u < SIDE;
        }
    }

    private static final Place JOINT = new Place(-1, 1, 0);

    private final Shape shape;
    private final List<Point> points = new ArrayList<>();
    private final double[] middle;
    /** A chain of blocks. */
    final List<Cell> line;
    /** One layer of blocks. */
    final List<Cell> surface;
    /** Blocks in all three dimensions; only those that can be seen. */
    final List<Cell> solid;
    /** The highest point. */
    final double[] tip;
    /** The middle of the line, about which it rolls. */
    final double lineU;
    final double lineY;
    final double height;
    /** How it leans over to swing around its foot, by how high above its foot it is to strike. */
    private final Map<Double, Lean> leans = new HashMap<>();

    private BossBody(Shape shape) {
        this.shape = shape;
        wander();
        this.middle = new double[] {points.stream().mapToDouble(Point::u).average().orElseThrow(),
            points.stream().mapToDouble(Point::y).average().orElseThrow()};
        this.line = line();
        this.surface = cells(flat());
        this.solid = cells(deep());
        this.lineU = line.stream().mapToDouble(Cell::u).average().orElseThrow();
        this.lineY = line.stream().mapToDouble(Cell::y).average().orElseThrow();
        Point highest = points.stream().max(Comparator.comparingDouble(Point::y)).orElseThrow();
        this.tip = new double[] {highest.u(), highest.y()};
        this.height = surface.stream().mapToDouble(Cell::y).max().orElseThrow() + 0.5;
    }

    /** By how many degrees the surface leans over, and how far from the foot it then passes through a level. */
    record Lean(double degrees, double[] swings) {
        /** Whether, swinging around, it leaves a ring at most {@code way} from a place {@code away} from the foot. */
        boolean hasGap(double away, double way) {
            for (double at = Math.max(3.5, away - way); at <= away + way; at += 0.25) {
                double place = at;
                if (Arrays.stream(swings).allMatch(swing -> Math.abs(swing - place) > 0.9)) return true;
            }
            return false;
        }
    }

    /** The best way to lean over for someone who is {@code level} blocks above its foot. */
    synchronized Lean leaning(double level) {
        return leans.computeIfAbsent(level, at -> {
            Lean best = new Lean(0, new double[0]);
            for (int degrees = 20; degrees <= 55; degrees += 5) {
                double[] reached = swings(Math.toRadians(degrees), at);
                // It should reach a good part of the ground and leave some.
                if (Math.abs(reached.length - 12) < Math.abs(best.swings().length - 12)) best = new Lean(degrees, reached);
            }
            return best;
        });
    }

    /** Grows a body, or takes it from those grown lately. */
    public static BossBody of(Shape shape) {
        BossBody grown = GROWN.get(shape);
        if (grown == null) {
            grown = new BossBody(shape);
            GROWN.put(shape, grown);
        }
        return grown;
    }

    /** The blocks it has in one of the {@link BossFight#LAST_PHASE} phases. */
    public List<Cell> cells(int phase) {
        return switch (phase) {
            case 1 -> line;
            case 2 -> surface;
            default -> solid;
        };
    }

    private Random strand(int index, int purpose) {
        return new Random(shape.strands().get(index) * 31L + purpose);
    }

    private static double between(double least, double most, Random random) {
        return least + (most - least) * random.nextDouble();
    }

    /** The line goes where it likes, but turns around when it gets too far away from where the body is. */
    private void wander() {
        Drift drift = shape.drift();
        Random whole = strand(0, 1);
        double width = between(drift.leastWidth, drift.mostWidth, whole);
        double height = between(drift.leastHeight, drift.mostHeight, whole);
        double middleU = between(-0.35, 0.35, whole) * width;
        double u = -0.5;
        double y = 0.45;
        double n = 0;
        double heading = Math.PI / 2 + between(-0.6, 0.6, whole);
        double curl = 0;
        double sway = 0;
        int darting = 0;
        int count = drift.length / Shape.STRANDS;
        for (int strand = 0; strand < Shape.STRANDS; strand++) {
            Random random = strand(strand, 2);
            double loose = between(drift.leastCurl, drift.mostCurl, random);
            double thickness = between(drift.leastThickness, drift.mostThickness, random);
            double wave = random.nextDouble() * 6;
            double pace = between(0.1, 0.4, random);
            for (int i = 0; i < count; i++) {
                // A flame is thin at its foot.
                double grown = drift == Drift.RISE ? clamp((y - 2) / 7, 0, 1) : 1;
                points.add(new Point(u, y, n, grown * Math.max(0, thickness + 0.8 * Math.sin(wave + i * pace))));
                if (points.size() < 3) {
                    y += STRIDE;
                    continue;
                }
                curl = curl * 0.86 + random.nextGaussian() * loose;
                heading += curl;
                double outU = middleU - u;
                double outY = height * 0.55 - y;
                double wide = drift == Drift.RISE ? width * (0.3 + y / height) : width;
                double away = Math.hypot(outU / wide, outY / (height * 0.5));
                if (darting > 0) {
                    if (--darting == 3) heading += Math.PI - 0.3;
                    curl = 0;
                } else if (away > 0.85) {
                    double turn = Math.atan2(outY, outU) - heading;
                    heading += Math.atan2(Math.sin(turn), Math.cos(turn)) * 0.4 * Math.min(2.2, away * away);
                } else if (random.nextDouble() < drift.darts) {
                    heading = Math.atan2(-outY, -outU) + between(-0.6, 0.6, random);
                    darting = 7;
                }
                u = clamp(u + Math.cos(heading) * STRIDE, 1 - SIDE, SIDE - 1);
                y = clamp(y + Math.sin(heading) * STRIDE, 0.5, TOP - 1);
                sway = sway * 0.9 + random.nextGaussian() * 0.12;
                n = clamp(n + sway, -3, 3);
                if (Math.abs(n) == 3) sway = 0;
            }
        }
    }

    private Look look(double a, double b, double c) {
        return shape.drift().look(a + shape.paint(), b, c);
    }

    private static double delay(int index) {
        return scatter(index, 5, 0) * 0.26;
    }

    private List<Cell> line() {
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            Point at = points.get(i);
            Point next = points.get(Math.min(i + 1, points.size() - 1));
            Point last = points.get(Math.max(i - 1, 0));
            double angle = Math.atan2(next.y() - last.y(), next.u() - last.u());
            double size = 0.875 + 0.012 * (i % 3);
            for (int step = 1; i >= 2 && step < 22 && isInLine(cells, at, angle, size); step++) size += (step % 2 == 0 ? step : -step) * 0.011;
            double forward = i < 2 ? 0 : (scatter(i, 1, 0) - 0.5) * 0.12 + at.n() * 0.03;
            for (int step = 1; i >= 2 && isFlush(cells, at, forward, size); step++) forward += (step % 2 == 0 ? step : -step) * APART;
            cells.add(new Cell(at.u(), at.y(), forward, angle, size, delay(i), i == 1 ? Look.JOINT : look(i, 2, 0)));
        }
        return List.copyOf(cells);
    }

    /** Whether a side of a block would be in the same plane as one of another block next to it that is turned like it, where the two would flicker. */
    private static boolean isInLine(List<Cell> cells, Point at, double angle, double size) {
        return cells.stream().anyMatch(cell -> {
            double u = at.u() - cell.u();
            double y = at.y() - cell.y();
            double less = Math.abs(cell.size() - size) / 2;
            // Turned a little against each other, their sides are closer somewhere else than in the middle.
            double turned = Math.abs(Math.sin(2 * (cell.angle() - angle)));
            double near = APART + turned / 2;
            return Math.hypot(u, y) < 1.3 && turned < 0.05
                && (Math.abs(Math.abs(u * Math.cos(angle) + y * Math.sin(angle)) - less) < near
                    || Math.abs(Math.abs(y * Math.cos(angle) - u * Math.sin(angle)) - less) < near);
        });
    }

    /** Whether a block would lie over another one with its face in the same plane, where the two would flicker. Also when the line closes like a fan. */
    private static boolean isFlush(List<Cell> cells, Point at, double forward, double size) {
        double away = Math.hypot(at.u(), at.y());
        return cells.stream().anyMatch(cell -> Math.abs(cell.n() - forward) < Math.abs(cell.size() - size) / 2 + 1.6 * APART
            && (Math.hypot(cell.u() - at.u(), cell.y() - at.y()) < 1.3 || Math.abs(Math.hypot(cell.u(), cell.y()) - away) < 0.9));
    }

    /** The line with its thickness, some of what it encloses, spikes, and pieces that have come off. */
    private Set<Place> flat() {
        Set<Place> places = new LinkedHashSet<>();
        for (Point point : points) addBall(places, point, false);
        addFoot(places);
        places.addAll(enclosed(places));
        addSpikes(places, false);
        places.removeIf(place -> !place.isAllowed());
        return places;
    }

    private Set<Place> deep() {
        Set<Place> places = new LinkedHashSet<>();
        for (Point point : points) addBall(places, point, true);
        addFoot(places);
        Set<Place> flat = new HashSet<>();
        for (Place place : places) flat.add(new Place(place.u(), place.y(), 0));
        // What closes up spans from strand to strand like a skin.
        for (Place place : enclosed(flat)) {
            Point nearest = points.stream()
                .min(Comparator.comparingDouble(point -> Math.hypot(point.u() - place.u() - 0.5, point.y() - place.y() - 0.5))).orElseThrow();
            places.add(new Place(place.u(), place.y(), (int) Math.round(nearest.n())));
        }
        addSpikes(places, true);
        // The joint is alone in its place, so that it can be seen from both sides.
        places.removeIf(place -> !place.isAllowed() || place.u() == JOINT.u() && place.y() == JOINT.y() && place.n() != 0);
        Set<Place> seen = new LinkedHashSet<>(places);
        seen.removeIf(place -> !place.equals(JOINT) && places.contains(place.moved(1, 0, 0)) && places.contains(place.moved(-1, 0, 0))
            && places.contains(place.moved(0, 1, 0)) && places.contains(place.moved(0, -1, 0))
            && places.contains(place.moved(0, 0, 1)) && places.contains(place.moved(0, 0, -1)));
        return seen;
    }

    private static void addFoot(Set<Place> places) {
        for (int u = -2; u < 2; u++) places.add(new Place(u, 0, 0));
        places.add(new Place(-2, 1, 0));
        places.add(new Place(0, 1, 0));
        places.add(JOINT);
    }

    private static void addBall(Set<Place> places, Point point, boolean deep) {
        double radius = point.thickness();
        double n = deep ? point.n() : 0;
        places.add(Place.at(point.u(), point.y(), n));
        int reach = (int) Math.ceil(radius);
        Place middle = Place.at(point.u(), point.y(), n);
        for (int du = -reach; du <= reach; du++) {
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dn = deep ? -reach : 0; dn <= (deep ? reach : 0); dn++) {
                    Place place = middle.moved(du, dy, dn);
                    double away = Math.sqrt(squared(place.u() + 0.5 - point.u()) + squared(place.y() + 0.5 - point.y()) + squared(place.n() - n));
                    if (away <= radius + 0.2) places.add(place);
                }
            }
        }
    }

    private static double squared(double value) {
        return value * value;
    }

    /** What the line encloses, seen from the front; some of its loops stay open. */
    private Set<Place> enclosed(Set<Place> places) {
        Set<Place> outside = new HashSet<>();
        Deque<Place> open = new ArrayDeque<>(List.of(new Place(-SIDE - 1, TOP, 0)));
        while (!open.isEmpty()) {
            Place place = open.pop();
            boolean beyond = place.u() < -SIDE - 1 || place.u() > SIDE || place.y() < 0 || place.y() > TOP;
            if (beyond || places.contains(place) || !outside.add(place)) continue;
            neighbours(place).forEach(open::push);
        }
        Set<Place> result = new LinkedHashSet<>();
        Set<Place> done = new HashSet<>();
        for (int u = -SIDE; u < SIDE; u++) {
            for (int y = 0; y < TOP; y++) {
                Place first = new Place(u, y, 0);
                if (outside.contains(first) || places.contains(first) || done.contains(first)) continue;
                List<Place> loop = new ArrayList<>();
                open.push(first);
                while (!open.isEmpty()) {
                    Place place = open.pop();
                    if (outside.contains(place) || places.contains(place) || place.y() < 0 || !done.add(place)) continue;
                    loop.add(place);
                    neighbours(place).forEach(open::push);
                }
                // Always the same for the same loop, whatever happens elsewhere.
                double chance = shape.drift().closed * (loop.size() < 40 ? 1 : 0.6);
                if (loop.size() < 3 || scatter(u + shape.paint(), y, 11) < chance) result.addAll(loop);
            }
        }
        return result;
    }

    private static List<Place> neighbours(Place place) {
        return List.of(place.moved(1, 0, 0), place.moved(-1, 0, 0), place.moved(0, 1, 0), place.moved(0, -1, 0));
    }

    private void addSpikes(Set<Place> places, boolean deep) {
        int count = points.size() / Shape.STRANDS;
        for (int strand = 0; strand < Shape.STRANDS; strand++) {
            Random random = strand(strand, 3);
            int spikes = (int) (shape.drift().spikes * between(0.5, 1.3, random) / Shape.STRANDS + random.nextDouble());
            int pieces = 1 + random.nextInt(2);
            for (int i = 0; i < spikes + pieces; i++) {
                Point from = points.get(strand * count + (strand == 0 ? 4 : 0) + random.nextInt(count - 4));
                boolean spike = i < spikes;
                double angle = spike ? Math.atan2(from.y() - middle[1], from.u() - middle[0]) + between(-0.5, 0.5, random)
                    : random.nextDouble() * Math.PI * 2;
                double forward = between(-1.2, 1.2, random);
                double flat = deep ? Math.cos(forward) : 1;
                double length = spike ? between(3, 7, random) : between(2.5, 4.5, random);
                for (double way = spike ? 0 : length; way <= length; way += 0.7) {
                    places.add(Place.at(from.u() + Math.cos(angle) * flat * way, Math.max(spike ? 0 : 1, from.y() + Math.sin(angle) * flat * way),
                        deep ? from.n() + Math.sin(forward) * way : 0));
                }
            }
        }
    }

    private List<Cell> cells(Collection<Place> places) {
        List<Cell> cells = new ArrayList<>();
        for (Place place : places) {
            Look look = place.equals(JOINT) ? Look.JOINT
                : place.n() > 0 && scatter(place.u(), place.y(), 9) < 0.08 ? Look.VOID : look(place.u(), place.y(), place.n());
            // Blocks next to each other, also across a corner, never have the same size: wherever they overlap, one is in front.
            double u = place.u() + 0.5;
            double y = place.y() + 0.5;
            cells.add(new Cell(u, y, place.n(), 0, 0.998 + 2 * APART * rank(u, y, place.n()), delay(cells.size()), look));
        }
        return List.copyOf(cells);
    }

    /** 0 to 7, and never the same for two places on the grid that touch, also across a corner. */
    static int rank(double u, double y, double n) {
        return Math.floorMod((int) Math.floor(u) + 2 * (int) Math.floor(y) + 4 * (int) Math.round(n), 8);
    }

    /** How far from its foot the surface passes through a level when it leans over, in half blocks, leaving out what is too close. */
    private double[] swings(double angle, double level) {
        boolean[] reached = new boolean[29];
        for (Cell cell : surface) {
            double y = cell.u() * Math.sin(angle) + cell.y() * Math.cos(angle) - level;
            double away = Math.abs(cell.u() * Math.cos(angle) - cell.y() * Math.sin(angle));
            if (y < -0.4 || y > 1.7) continue;
            for (int i = 0; i < reached.length; i++) {
                if (Math.abs(i / 2.0 - away) <= 0.5) reached[i] = true;
            }
        }
        List<Double> swings = new ArrayList<>();
        for (int i = 5; i < reached.length; i++) {
            if (reached[i]) swings.add(i / 2.0);
        }
        return swings.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
