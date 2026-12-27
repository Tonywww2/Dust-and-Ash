package com.tonywww.dustandash.content.illumiarm.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Where light goes. The server asks it who is hit, and a client where a beam ends that it draws. */
public final class LightPath {
    private LightPath() {
    }

    /**
     * What a beam does on its way.
     *
     * @param count   how many beams
     * @param spread  degrees from one to the next
     * @param reach   how far each goes, in blocks
     * @param width   how far beside its middle it still hits
     * @param targets how many each goes through, the last of which stops it
     */
    public record Shot(int count, double spread, double reach, double width, int targets) {
    }

    /** One beam: where it ends, and whom it reaches, the nearest first. */
    public record Beam(Vec3 end, List<LivingEntity> targets) {
    }

    private record Reached(LivingEntity target, double distance) {
    }

    /** All beams of a shot from {@code eye}, the middle one towards {@code look}, which is one block long. */
    public static List<Beam> beams(Player player, Vec3 eye, Vec3 look, Shot shot) {
        List<Beam> beams = new ArrayList<>();
        Vec3 right = look.cross(up(look));
        for (int index = 0; index < shot.count(); index++) {
            double angle = Math.toRadians((index - (shot.count() - 1) / 2D) * shot.spread());
            beams.add(beam(player, eye, look.scale(Math.cos(angle)).add(right.scale(Math.sin(angle))), shot));
        }
        return beams;
    }

    /** At a right angle to {@code look}, and as far up as that allows. */
    public static Vec3 up(Vec3 look) {
        double flat = Math.sqrt(look.x() * look.x() + look.z() * look.z());
        return flat < 1.0E-4 ? new Vec3(1, 0, 0) : new Vec3(-look.x() / flat * look.y(), flat, -look.z() / flat * look.y());
    }

    private static Beam beam(Player player, Vec3 eye, Vec3 direction, Shot shot) {
        Level level = player.level();
        // What can be looked through lets light through.
        HitResult wall = level.clip(new ClipContext(eye, eye.add(direction.scale(shot.reach())), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        Vec3 end = wall.getLocation();
        List<Reached> reached = new ArrayList<>();
        for (Entity entity : level.getEntities(player, new AABB(eye, end).inflate(shot.width() + 1), Entity::isPickable)) {
            LivingEntity target = Hits.target(player, entity);
            if (target == null || reached.stream().anyMatch(other -> other.target() == target)) {
                continue;
            }
            AABB box = entity.getBoundingBox().inflate(shot.width());
            if (box.contains(eye)) {
                reached.add(new Reached(target, 0));
            } else {
                box.clip(eye, end).ifPresent(at -> reached.add(new Reached(target, at.distanceTo(eye))));
            }
        }
        reached.sort(Comparator.comparingDouble(Reached::distance));
        if (reached.size() >= shot.targets()) {
            Reached last = reached.get(shot.targets() - 1);
            // Into the last one, not only up to its skin.
            end = eye.add(direction.scale(Math.min(end.distanceTo(eye), last.distance() + shot.width() + last.target().getBbWidth() / 2)));
        }
        return new Beam(end, reached.stream().limit(shot.targets()).map(Reached::target).toList());
    }

    /**
     * Everyone within {@code reach} of the eye and within {@code degrees} around a direction, the nearest first, and how far they are.
     *
     * @param turn degrees that the direction is right of where the player looks
     */
    public static Map<LivingEntity, Double> cone(Player player, double turn, double reach, double degrees) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        double angle = Math.toRadians(turn);
        Vec3 direction = look.scale(Math.cos(angle)).add(look.cross(up(look)).scale(Math.sin(angle)));
        double least = Math.cos(Math.toRadians(Math.min(180, degrees / 2)));
        List<Reached> reached = new ArrayList<>();
        for (Entity entity : player.level().getEntities(player, new AABB(eye, eye).inflate(reach + 1), Entity::isPickable)) {
            LivingEntity target = Hits.target(player, entity);
            if (target == null || reached.stream().anyMatch(other -> other.target() == target)) {
                continue;
            }
            Vec3 nearest = nearest(entity.getBoundingBox(), eye);
            double distance = nearest.distanceTo(eye);
            Vec3 middle = entity.getBoundingBox().getCenter().subtract(eye);
            boolean isAhead = distance < 0.5 || middle.normalize().dot(direction) >= least || distance > 0 && nearest.subtract(eye).normalize().dot(direction) >= least
                || entity.getBoundingBox().clip(eye, eye.add(direction.scale(reach))).isPresent();
            if (distance <= reach && isAhead && player.hasLineOfSight(target)) {
                reached.add(new Reached(target, distance));
            }
        }
        reached.sort(Comparator.comparingDouble(Reached::distance));
        Map<LivingEntity, Double> targets = new LinkedHashMap<>();
        reached.forEach(one -> targets.put(one.target(), one.distance()));
        return targets;
    }

    private static Vec3 nearest(AABB box, Vec3 to) {
        return new Vec3(within(to.x(), box.minX, box.maxX), within(to.y(), box.minY, box.maxY), within(to.z(), box.minZ, box.maxZ));
    }

    private static double within(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    /** Everyone whom the player may hit within {@code radius} of a place. */
    public static List<LivingEntity> around(Player player, Vec3 place, double radius) {
        return player.level().getEntities(player, new AABB(place, place).inflate(radius), Entity::isPickable).stream()
            .filter(entity -> nearest(entity.getBoundingBox(), place).distanceTo(place) <= radius)
            .map(entity -> Hits.target(player, entity)).filter(Objects::nonNull).distinct().toList();
    }
}
