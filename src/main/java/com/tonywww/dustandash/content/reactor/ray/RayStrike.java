package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.content.reactor.beam.NeutronBeam;
import com.tonywww.dustandash.content.reactor.chamber.LooseItems;
import com.tonywww.dustandash.content.reactor.radiation.Radioactivity;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What a ray does to everything on its way. */
public final class RayStrike {
    /** What is left of the ray behind a creature. */
    public static final double SHARE_BEHIND_TARGET = 0.75;
    /** The part of the damage to creatures that hold little water. */
    public static final double DRY_SHARE = 0.5;
    /** How many blocks become radioactive at most. */
    private static final int MOST_BLOCKS = 16;
    private static final String GUN_MESSAGE = "death.attack.neutron_ray";

    private RayStrike() {
    }

    /** @param owner who holds the weapon, which does not hurt them */
    static void strike(ServerLevel level, List<Vec3> path, RayPower power, @Nullable LivingEntity owner) {
        DamageSource source = owner == null ? PlatformEntities.damage(level, NeutronBeam.DAMAGE, null, null)
            : PlatformEntities.damage(level, NeutronBeam.DAMAGE, owner, owner.position(), GUN_MESSAGE);
        double share = 1;
        for (NeutronRay.Hit<LivingEntity> hit : NeutronRay.hits(level, path, LivingEntity.class, entity -> isTarget(entity, owner))) {
            LivingEntity target = hit.entity();
            double damage = power.against(target) * share * (target.getType().builtInRegistryHolder().is(ModTags.EntityTypes.HOLDS_LITTLE_WATER) ? DRY_SHARE : 1);
            PlatformEntities.allowNextHit(target);
            if (PlatformEntities.hurt(target, source, (float) damage)) {
                Radioactivity.expose(target, power.activation() * share);
            }
            share *= SHARE_BEHIND_TARGET;
        }
        int absorbed = (int) (power.neutrons() * ReactorConfig.RAYS.itemShare());
        NeutronRay.hits(level, path, ItemEntity.class, ItemEntity::isAlive).forEach(hit -> LooseItems.bombard(level, hit.entity(), absorbed));
        if (power.activation() > 0) {
            Radioactivity.activate(level, NeutronRay.blocks(level, path, MOST_BLOCKS), power.activation());
        }
    }

    private static boolean isTarget(LivingEntity entity, @Nullable LivingEntity owner) {
        return entity.isAlive() && !entity.isSpectator() && (owner == null || entity != owner && !shares(owner, entity));
    }

    /** What the owner rides, and who sits on it with them. */
    private static boolean shares(Entity owner, Entity entity) {
        return owner.getRootVehicle() == entity.getRootVehicle();
    }
}
