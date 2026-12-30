package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.curio.OutsideEntity;
import com.tonywww.dustandash.content.equipment.curio.OutsideGround.Cell;
import com.tonywww.dustandash.content.equipment.curio.OutsidePacket;
import com.tonywww.dustandash.platform.client.BlockTextures;
import com.tonywww.dustandash.platform.client.PlatformView;
import com.tonywww.dustandash.platform.client.WorldShape;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ground that all open rifts of a world cover together, on the client. However many of them lie on one block, it is drawn once;
 * what lies still is kept as few large pieces, section by section, and only sections in view are drawn. Its edges are torn and
 * never keep still, but only close to the eye, and the more of it there is, the closer.
 */
public final class OutsideField {
    private static final int WIDE = OutsideCover.WIDE;
    private static final int[][] SIDES = OutsideCover.SIDES;
    private static final double GROWS = 21;
    private static final double RISES = 14;
    private static final double HIGHEST = 1.7;
    private static final int LOOKS_EVERY = 10;
    /** Sections that are farther away are not looked at again when their blocks change. */
    private static final double LOOKS = 96;
    /** An edge consists of quarters of blocks. */
    private static final int PARTS = 4;
    private static final double FAR = 160;
    private static final double NEAR = 40;
    private static final double NEAR_LOOSE = 28;
    private static final double NEAR_RISING = 16;
    private static final double NEAR_PLANTS = 48;
    /** What covers plants is rougher from here on, and still rougher from there on. */
    private static final double ROUGH_PLANTS = 10;
    private static final double ROUGHER_PLANTS = 20;
    /** With more blocks than that around the eye, everything that moves is only seen from closer by. */
    private static final double MANY = 1500;
    /** So many blocks above the ground a plant may be. */
    private static final int PLANT = 3;

    @Nullable
    private static OutsideField field;

    /** A rift, and what it has covered. */
    private static final class Member {
        private final Set<Cell> cells = new HashSet<>();
        private int strikes;
        private boolean closed;
    }

    /** A block that is covered. */
    private static final class Spot {
        private final Cell cell;
        private double top;
        private int holders;
        private double since;
        /** When the last rift let go of it. */
        private double left = Double.NaN;
        private double struck = Double.NEGATIVE_INFINITY;
        /** On which sides nothing is covered, a bit for each. */
        private int open;
        /** Which of its parts are there at the moment, a bit for each. */
        private int parts;
        private int partsAt = -1;

        private Spot(Cell cell) {
            this.cell = cell;
        }

        private double grown(double time) {
            double grown = part((time - since) / GROWS);
            return Double.isNaN(left) ? grown : Math.min(grown, part(1 - (time - left) / OutsideEntity.CLOSES));
        }
    }

    /** What stands on a covered block without being in the way of anyone. */
    private record Plant(BlockState state, double x, double y, double z, AABB box) {
    }

    private static final class Section {
        private final int west;
        private final int north;
        private final List<Spot> spots = new ArrayList<>();
        private boolean changed = true;
        private double down;
        private double up;
        /** What lies still, see {@link OutsideCover}: without the blocks at the edges, and those alone. */
        private double[][] whole = {};
        private double[][] edges = {};
        private double[][] steps = {};
        private final List<Spot> torn = new ArrayList<>();
        private final List<Spot> growing = new ArrayList<>();
        private final List<Spot> loose = new ArrayList<>();
        private final List<Plant> plants = new ArrayList<>();

        private Section(int west, int north) {
            this.west = west;
            this.north = north;
        }

        private double away(Vec3 eye) {
            double x = Math.max(0, Math.max(west - eye.x(), eye.x() - west - WIDE));
            double z = Math.max(0, Math.max(north - eye.z(), eye.z() - north - WIDE));
            return Math.hypot(x, z);
        }

        /** Whether anything of it could be on the screen, with all that goes up from it. */
        private boolean isInView() {
            return PlatformView.sees(new AABB(west - 1, down - 1, north - 1, west + WIDE + 1, up + 6, north + WIDE + 1));
        }
    }

    private final Level level;
    /** An entity that comes back is another one than before, though the two are equal. */
    private final Map<OutsideEntity, Member> members = new IdentityHashMap<>();
    private final Set<OutsideEntity> ticked = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Long2ObjectMap<Spot> spots = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectMap<Section> sections = new Long2ObjectOpenHashMap<>();
    private final List<Spot> closing = new ArrayList<>();
    private final List<Spot> rising = new ArrayList<>();
    private int clock;
    private double detail = 1;
    @Nullable
    private OutsideEntity drawnBy;

    private OutsideField(Level level) {
        this.level = level;
    }

    private static OutsideField of(Level level) {
        if (field == null || field.level != level || !field.members.isEmpty() && field.members.keySet().stream().allMatch(OutsideEntity::isRemoved)) {
            field = new OutsideField(level);
        }
        return field;
    }

    static void clear() {
        field = null;
    }

    // What happens to it

    static void follow(OutsideEntity rift, OutsidePacket message) {
        OutsideField field = of(rift.level());
        Member member = field.members.computeIfAbsent(rift, key -> new Member());
        message.dropped().forEach(cell -> field.release(member, cell));
        if (!member.closed) {
            message.added().forEach(cell -> field.hold(member, cell));
        }
    }

    /** Once for each tick of a rift. */
    public static void tick(OutsideEntity rift) {
        OutsideField field = of(rift.level());
        if (!field.ticked.add(rift)) {
            // The first one to come again: all of them have had their turn.
            field.ticked.clear();
            field.ticked.add(rift);
            field.goOn();
        }
        Member member = field.members.computeIfAbsent(rift, key -> new Member());
        if (rift.isClosed() && !member.closed) {
            member.closed = true;
            field.leave(member);
        }
        if (member.strikes != rift.strikes()) {
            member.strikes = rift.strikes();
            field.strike(member);
        }
    }

    private void goOn() {
        clock++;
        members.entrySet().removeIf(entry -> {
            if (entry.getKey().isRemoved()) {
                leave(entry.getValue());
                return true;
            }
            return false;
        });
        closing.removeIf(spot -> {
            if (Double.isNaN(spot.left)) {
                return true;
            }
            if (clock - spot.left < OutsideEntity.CLOSES) {
                return false;
            }
            remove(spot);
            return true;
        });
        rising.removeIf(spot -> clock - spot.struck > RISES);
        Vec3 eye = PlatformView.eye();
        // The game does not draw entities where it has not drawn the world yet, so the nearest one draws the ground.
        drawnBy = members.keySet().stream().min(Comparator.comparingDouble(rift -> rift.position().distanceToSqr(eye))).orElse(null);
        double around = 0;
        for (Section section : sections.values()) {
            double away = section.away(eye);
            if (away < NEAR) {
                around += section.spots.size();
            }
            if (away < LOOKS && Math.floorMod(section.west / WIDE * 7 + section.north / WIDE * 3 + clock, LOOKS_EVERY) == 0) {
                look(section);
            }
            section.changed |= section.growing.stream().anyMatch(spot -> spot.grown(clock) >= 1);
        }
        detail = Math.min(1, Math.sqrt(MANY / Math.max(1, around)));
    }

    private void hold(Member member, Cell cell) {
        if (!member.cells.add(cell)) {
            return;
        }
        long key = key(cell.x(), cell.y(), cell.z());
        Spot spot = spots.get(key);
        if (spot == null) {
            spot = new Spot(cell);
            spot.top = top(cell);
            spot.since = clock;
            spots.put(key, spot);
            section(cell).spots.add(spot);
            change(cell);
        } else if (!Double.isNaN(spot.left)) {
            spot.since = clock - GROWS * spot.grown(clock);
            spot.left = Double.NaN;
            change(cell);
        }
        spot.holders++;
    }

    private void release(Member member, Cell cell) {
        if (member.cells.remove(cell)) {
            release(cell);
        }
    }

    private void leave(Member member) {
        member.cells.forEach(this::release);
        member.cells.clear();
    }

    private void release(Cell cell) {
        Spot spot = spots.get(key(cell.x(), cell.y(), cell.z()));
        if (spot != null && --spot.holders == 0) {
            spot.left = clock;
            closing.add(spot);
            change(cell);
        }
    }

    private void remove(Spot spot) {
        spots.remove(key(spot.cell.x(), spot.cell.y(), spot.cell.z()));
        Section section = section(spot.cell);
        section.spots.remove(spot);
        section.changed = true;
        if (section.spots.isEmpty()) {
            sections.remove(BlockPos.asLong(section.west >> 4, 0, section.north >> 4));
        }
    }

    private void strike(Member member) {
        Vec3 eye = PlatformView.eye();
        for (Cell cell : member.cells) {
            if (Math.hypot(cell.x() + 0.5 - eye.x(), cell.z() + 0.5 - eye.z()) < NEAR_RISING) {
                Spot spot = spots.get(key(cell.x(), cell.y(), cell.z()));
                if (spot != null) {
                    if (clock - spot.struck > RISES) {
                        rising.add(spot);
                    }
                    spot.struck = clock;
                }
            }
        }
    }

    private static long key(int x, int y, int z) {
        return BlockPos.asLong(x, y, z);
    }

    private Section section(Cell cell) {
        return sections.computeIfAbsent(BlockPos.asLong(cell.x() >> 4, 0, cell.z() >> 4), key -> new Section(cell.x() >> 4 << 4, cell.z() >> 4 << 4));
    }

    /** Its section has to be put together again, and so do those beside it if it lies at their edge. */
    private void change(Cell cell) {
        for (int[] side : SIDES) {
            for (int far = 0; far < 2; far++) {
                Section section = sections.get(BlockPos.asLong(cell.x() + side[0] * far >> 4, 0, cell.z() + side[1] * far >> 4));
                if (section != null) {
                    section.changed = true;
                }
            }
        }
    }

    // How it lies

    private void look(Section section) {
        for (Spot spot : section.spots) {
            double top = top(spot.cell);
            if (top != spot.top) {
                spot.top = top;
                change(spot.cell);
            }
        }
        // What grows on it may be another one by now.
        section.changed = true;
    }

    private double top(Cell cell) {
        BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
        BlockState above = level.getBlockState(pos.above());
        if (above.getBlock() instanceof SnowLayerBlock) {
            return cell.y() + 1 + above.getShape(level, pos.above()).max(Direction.Axis.Y);
        }
        var shape = level.getBlockState(pos).getCollisionShape(level, pos);
        return cell.y() + (shape.isEmpty() ? 1 : shape.max(Direction.Axis.Y));
    }

    /** What is covered beside a block, not more than one block higher or lower. */
    @Nullable
    private Spot beside(Spot spot, int[] side) {
        for (int up : new int[] {0, 1, -1}) {
            Spot other = spots.get(key(spot.cell.x() + side[0], spot.cell.y() + up, spot.cell.z() + side[1]));
            if (other != null && Double.isNaN(other.left)) {
                return other;
            }
        }
        return null;
    }

    private void putTogether(Section section) {
        section.changed = false;
        section.torn.clear();
        section.growing.clear();
        section.loose.clear();
        section.plants.clear();
        section.down = Double.POSITIVE_INFINITY;
        section.up = Double.NEGATIVE_INFINITY;
        OutsideCover cover = new OutsideCover(section.west, section.north);
        for (Spot spot : section.spots) {
            section.down = Math.min(section.down, spot.top - 1);
            section.up = Math.max(section.up, spot.top);
            int x = spot.cell.x();
            int z = spot.cell.z();
            boolean still = Double.isNaN(spot.left) && spot.grown(clock) >= 1;
            spot.open = 0;
            for (int side = 0; side < SIDES.length; side++) {
                Spot other = beside(spot, SIDES[side]);
                if (other == null) {
                    spot.open |= 1 << side;
                } else if (still && other.top < spot.top - 1e-3) {
                    cover.addStep(x, z, spot.top, side, other.top);
                }
            }
            if (!still) {
                section.growing.add(spot);
                continue;
            }
            cover.add(x, z, spot.top, spot.open != 0);
            if (spot.open != 0) {
                section.torn.add(spot);
            }
            if (scatter(x * 31 + 7, z * 17 + 3) <= 0.4) {
                section.loose.add(spot);
            }
            addPlants(section, spot);
        }
        section.whole = cover.flat(false);
        section.edges = cover.flat(true);
        section.steps = cover.upright();
    }

    private void addPlants(Section section, Spot spot) {
        for (int up = 1; up <= PLANT; up++) {
            BlockPos pos = new BlockPos(spot.cell.x(), spot.cell.y() + up, spot.cell.z());
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty() || state.getBlock() instanceof SnowLayerBlock) {
                return;
            }
            Vec3 aside = BlockTextures.aside(state, level, pos);
            section.plants.add(new Plant(state, pos.getX() + aside.x(), pos.getY() + aside.y(), pos.getZ() + aside.z(), new AABB(pos).inflate(0.5)));
            section.up = Math.max(section.up, pos.getY() + 1);
        }
    }

    // How it looks

    /** The ground, if it is up to {@code rift} to draw it for all of them. */
    @Nullable
    static WorldShape shape(OutsideEntity rift, Vec3 at, float partialTick) {
        OutsideField field = of(rift.level());
        if (field.drawnBy == null || field.drawnBy.isRemoved()) {
            field.drawnBy = rift;
        }
        return field.drawnBy == rift && !field.sections.isEmpty() ? field.new Ground(at, PlatformView.eye(), PlatformView.look(), field.clock + partialTick) : null;
    }

    /** How much of what moves there is to see: less of it, the more is open around the eye. */
    static double detail(OutsideEntity rift) {
        return of(rift.level()).detail / Math.sqrt(Math.max(1, of(rift.level()).members.size() / 16D));
    }

    /** @param at where the entity is that draws it */
    private final class Ground implements WorldShape {
        private final Vec3 at;
        private final Vec3 eye;
        private final Vec3 look;
        private final double time;

        private Ground(Vec3 at, Vec3 eye, Vec3 look, double time) {
            this.at = at;
            this.eye = eye;
            this.look = look;
            this.time = time;
        }

        @Override
        public Mode mode() {
            return Mode.HOLES;
        }

        @Override
        public void draw(Vertices vertices) {
            OutsidePieces pieces = new OutsidePieces(vertices, at, eye);
            for (Section section : sections.values()) {
                if (section.changed) {
                    putTogether(section);
                }
                double away = section.away(eye);
                if (away < FAR && section.isInView()) {
                    draw(pieces, section, away);
                }
            }
            for (Spot spot : rising) {
                drawRising(pieces, spot);
            }
        }

        private void draw(OutsidePieces pieces, Section section, double away) {
            for (double[] piece : section.whole) {
                pieces.plane(piece);
            }
            for (double[] step : section.steps) {
                pieces.wall(step[0], step[1], step[2], step[3], step[4], step[5]);
            }
            if (away < NEAR * detail) {
                section.torn.forEach(spot -> drawTorn(pieces, spot));
            } else {
                for (double[] piece : section.edges) {
                    pieces.plane(piece);
                }
            }
            section.growing.forEach(spot -> drawTorn(pieces, spot));
            if (away < NEAR_LOOSE * detail) {
                section.loose.forEach(spot -> drawLoose(pieces, spot));
            }
            if (away < NEAR_PLANTS * detail) {
                for (Plant plant : section.plants) {
                    if (PlatformView.sees(plant.box)) {
                        double far = plant.box.getCenter().distanceTo(eye);
                        int rough = far < ROUGH_PLANTS ? 0 : far < ROUGHER_PLANTS ? 1 : 2;
                        pieces.plant(BlockTextures.outline(plant.state, rough), plant.x, plant.y, plant.z);
                    }
                }
            }
        }

        /** The edge is torn, and grows and shrinks all the time. */
        private void drawTorn(OutsidePieces pieces, Spot spot) {
            if (spot.partsAt != (int) time) {
                spot.partsAt = (int) time;
                spot.parts = parts(spot);
            }
            double size = 1D / PARTS;
            int left = spot.parts;
            while (left != 0) {
                int first = Integer.numberOfTrailingZeros(left);
                int row = first / PARTS;
                int from = first % PARTS;
                int to = from + 1;
                while (to < PARTS && (left >> row * PARTS + to & 1) != 0) {
                    to++;
                }
                int run = (1 << to) - (1 << from);
                int below = row;
                while (below < PARTS && (left >> below * PARTS & run) == run) {
                    left &= ~(run << below * PARTS);
                    below++;
                }
                int x = spot.cell.x();
                int z = spot.cell.z();
                pieces.plane(OutsideCover.flat(x + row * size, z + from * size, x + below * size, z + to * size, spot.top));
            }
        }

        private int parts(Spot spot) {
            double grown = spot.grown(time);
            int parts = 0;
            for (int i = 0; i < PARTS; i++) {
                for (int j = 0; j < PARTS; j++) {
                    double chance = scatter(spot.cell.x() * PARTS + i, spot.cell.z() * PARTS + j);
                    int inside = PARTS;
                    inside = (spot.open & 1) != 0 ? Math.min(inside, i) : inside;
                    inside = (spot.open & 2) != 0 ? Math.min(inside, PARTS - 1 - i) : inside;
                    inside = (spot.open & 4) != 0 ? Math.min(inside, j) : inside;
                    inside = (spot.open & 8) != 0 ? Math.min(inside, PARTS - 1 - j) : inside;
                    double torn = 1.4 * chance + 1.3 * (0.5 + 0.5 * Math.sin(time * (0.03 + 0.05 * chance) + chance * 97));
                    if (grown > chance && inside + 0.6 > torn) {
                        parts |= 1 << i * PARTS + j;
                    }
                }
            }
            return parts;
        }

        /** After a strike pieces of the ground go up. Of the lower ones nothing would be seen: they are as black as the ground. */
        private void drawRising(OutsidePieces pieces, Spot spot) {
            double x = spot.cell.x() + 0.5 - eye.x();
            double z = spot.cell.z() + 0.5 - eye.z();
            double part = (time - spot.struck) / RISES;
            if (part <= 0 || part >= 1 || spot.grown(time) < 1 || Math.hypot(x, z) > NEAR_RISING * detail || x * look.x() + z * look.z() < -8) {
                return;
            }
            double rise = HIGHEST * Math.sin(Math.PI * Math.sqrt(part));
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 2; j++) {
                    double chance = scatter(spot.cell.x() * 2 + i, spot.cell.z() * 2 + j);
                    double lifted = rise * chance * chance * chance;
                    if (lifted > 0.1) {
                        double west = spot.cell.x() + i * 0.5;
                        double north = spot.cell.z() + j * 0.5;
                        pieces.box(west, spot.top, north, west + 0.5, spot.top + lifted, north + 0.5);
                    }
                }
            }
        }

        /** Small pieces go up from it and are gone. */
        private void drawLoose(OutsidePieces pieces, Spot spot) {
            int x = spot.cell.x();
            int z = spot.cell.z();
            double chance = scatter(x * 31 + 7, z * 17 + 3);
            double clock = time / (50 + 100 * chance) + chance * 13;
            int turn = (int) Math.floor(clock);
            double part = clock - turn;
            double size = (0.05 + 0.12 * scatter(turn, x)) * Math.min(1, part * 6) * (1 - part);
            double toX = x + 0.15 + 0.7 * scatter(turn + 5, z);
            double toZ = z + 0.15 + 0.7 * scatter(x, turn + 9);
            double toY = spot.top + 0.1 + part * (1.4 + 4 * chance);
            pieces.box(toX - size, toY - size, toZ - size, toX + size, toY + size, toZ + size);
        }
    }

    static double part(double value) {
        return Math.max(0, Math.min(1, value));
    }

    /** From 0 to 1, always the same for the same two numbers. */
    static double scatter(int one, int two) {
        long mixed = (one * 0x9E3779B97F4A7C15L ^ two * 0xC2B2AE3D27D4EB4FL) * 0xD6E8FEB86659FD93L;
        return ((mixed ^ mixed >>> 32) >>> 11 & 0xFFFFF) / (double) 0x100000;
    }
}
