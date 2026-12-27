package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a ray does in one strike.
 *
 * @param damage      the damage to everyone
 * @param healthShare the additional damage, as a share of the health the target has left
 * @param neutrons    how many neutrons fly in it, for what they do to items
 * @param activation  how radioactive it makes what it hits; 1 is that of {@link #NEUTRONS}
 */
public record RayPower(double damage, double healthShare, int neutrons, double activation) {
    /** The neutrons of a strike of the gun, the measure for everything else. */
    public static final int NEUTRONS = 1280;
    /** The neutrons per tick for one step of a death ray. */
    private static final double NEUTRONS_PER_STEP = 64;

    /** A strike of a death ray with the neutrons of {@code ticks}. */
    public static RayPower ofDeathRay(int neutrons, int ticks) {
        double steps = Math.min(ReactorConfig.RAYS.deathRayMost(), neutrons / (double) ticks / NEUTRONS_PER_STEP);
        return new RayPower(steps * ReactorConfig.RAYS.deathRayDamage(), steps * ReactorConfig.RAYS.deathRayHealth(), neutrons,
            neutrons / (double) NEUTRONS);
    }

    public static RayPower ofGun(double activation) {
        return new RayPower(ReactorConfig.RAYS.gunDamage(), ReactorConfig.RAYS.gunHealth(), NEUTRONS, activation);
    }

    public float against(LivingEntity target) {
        return (float) (damage + healthShare * target.getHealth());
    }
}
