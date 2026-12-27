package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.beam.NeutronBeam;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The way of the neutrons that a weapon shoots, as a line from point to point. They fly through stone and metal and end at the first
 * water. The server and every client find the same way, so nobody has to be told of it.
 */
public final class NeutronRay {
    /** How far the ray looks for the next target. */
    private static final double SIGHT = 16;
    /** The cosine of the widest angle between the ray and a target that it turns to. */
    private static final double WIDEST_VIEW = Math.cos(Math.toRadians(40));
    /** How far the ray turns within a block, in radians. */
    private static final double TURN = Math.toRadians(9);
    /** A ray is a bit thicker than a line. */
    private static final double THICKNESS = 0.15;

    private NeutronRay() {
    }

    /** Something the ray goes through, and how far from its start. */
    public record Hit<E extends Entity>(E entity, double distance) {
    }

    /** The straight way of a ray that is {@code range} blocks long if no water is in between. */
    public static List<Vec3> straight(Level level, Vec3 from, Vec3 direction, double range) {
        Vec3 to = from.add(direction.scale(range));
        Vec3 end = end(level, from, to);
        return List.of(from, end == null ? to : end);
    }

    /** The way of a ray that turns to the monsters in front of it, one after the other. {@code owner} is not one of them. */
    public static List<Vec3> seeking(Level level, Vec3 from, Vec3 direction, double range, @Nullable Entity owner) {
        List<LivingEntity> prey = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(range),
            entity -> entity instanceof Enemy && entity != owner && entity.isAlive() && !entity.isSpectator()));
        List<Vec3> path = new ArrayList<>();
        path.add(from);
        Vec3 at = from;
        Vec3 heading = direction.normalize();
        for (double left = range; left > 0; left--) {
            LivingEntity target = next(prey, at, heading);
            if (target != null) {
                heading = turn(heading, target.getBoundingBox().getCenter().subtract(at).normalize());
            }
            Vec3 to = at.add(heading.scale(Math.min(1, left)));
            Vec3 end = end(level, at, to);
            path.add(end == null ? to : end);
            if (end != null) {
                break;
            }
            Vec3 start = at;
            prey.removeIf(entity -> meets(entity, start, to) != null);
            at = to;
        }
        return path;
    }

    /** The nearest target in view. */
    @Nullable
    private static LivingEntity next(List<LivingEntity> prey, Vec3 at, Vec3 heading) {
        LivingEntity nearest = null;
        double shortest = SIGHT * SIGHT;
        for (LivingEntity entity : prey) {
            Vec3 way = entity.getBoundingBox().getCenter().subtract(at);
            double distance = way.lengthSqr();
            if (distance < shortest && way.dot(heading) >= WIDEST_VIEW * Math.sqrt(distance)) {
                shortest = distance;
                nearest = entity;
            }
        }
        return nearest;
    }

    private static Vec3 turn(Vec3 heading, Vec3 wanted) {
        double angle = Math.acos(Math.max(-1, Math.min(1, heading.dot(wanted))));
        if (angle <= TURN) {
            return wanted;
        }
        double share = TURN / angle;
        return heading.scale(1 - share).add(wanted.scale(share)).normalize();
    }

    /** Where water or the edge of the loaded world ends the way between two points; {@code null} if nothing does. */
    @Nullable
    private static Vec3 end(Level level, Vec3 from, Vec3 to) {
        return BlockGetter.traverseBlocks(from, to, level, (world, pos) -> {
            if (!world.hasChunkAt(pos) || NeutronBeam.stops(world.getBlockState(pos))) {
                AABB box = new AABB(pos);
                return box.contains(from) ? from : box.clip(from, to).orElse(from);
            }
            return null;
        }, world -> null);
    }

    /** The entities of a kind on the way, the first one first. */
    public static <E extends Entity> List<Hit<E>> hits(Level level, List<Vec3> path, Class<E> kind, Predicate<? super E> which) {
        AABB around = new AABB(path.get(0), path.get(0));
        for (Vec3 point : path) {
            around = around.minmax(new AABB(point, point));
        }
        List<Hit<E>> hits = new ArrayList<>();
        for (E entity : level.getEntitiesOfClass(kind, around.inflate(THICKNESS), which)) {
            double passed = 0;
            for (int index = 1; index < path.size(); index++) {
                Vec3 from = path.get(index - 1);
                Vec3 to = path.get(index);
                Vec3 point = meets(entity, from, to);
                if (point != null) {
                    hits.add(new Hit<>(entity, passed + from.distanceTo(point)));
                    break;
                }
                passed += from.distanceTo(to);
            }
        }
        hits.sort(Comparator.comparingDouble(Hit::distance));
        return hits;
    }

    @Nullable
    private static Vec3 meets(Entity entity, Vec3 from, Vec3 to) {
        AABB box = entity.getBoundingBox().inflate(THICKNESS);
        if (box.contains(from)) {
            return from;
        }
        Optional<Vec3> point = box.clip(from, to);
        return point.orElse(null);
    }

    /** The solid blocks on the way, the first one first and at most {@code most}. */
    public static List<BlockPos> blocks(Level level, List<Vec3> path, int most) {
        List<BlockPos> blocks = new ArrayList<>();
        for (int index = 1; index < path.size() && blocks.size() < most; index++) {
            BlockGetter.traverseBlocks(path.get(index - 1), path.get(index), blocks, (found, pos) -> {
                if (level.hasChunkAt(pos) && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                        && (found.isEmpty() || !found.get(found.size() - 1).equals(pos))) {
                    found.add(pos.immutable());
                }
                return found.size() >= most ? found : null;
            }, found -> found);
        }
        return blocks;
    }
}
