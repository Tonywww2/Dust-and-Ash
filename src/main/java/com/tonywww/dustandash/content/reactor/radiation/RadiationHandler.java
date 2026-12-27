package com.tonywww.dustandash.content.reactor.radiation;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** Another mod that knows radiation. If one is there, it takes the place of the mod's own radioactivity. */
public interface RadiationHandler {
    /**
     * A creature becomes radioactive.
     *
     * @param amount 1 for every strike of the gun
     * @return whether the other mod takes care of it
     */
    boolean expose(LivingEntity target, double amount);

    /** The same for a place in the world. */
    boolean pollute(ServerLevel level, BlockPos pos, double amount);
}
