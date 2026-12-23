package com.tonywww.dustandash.platform.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** Boxes between block positions; the game's own constructor includes the second block since 1.20.5. */
public final class PlatformGeometry {
    private PlatformGeometry() {
    }

    /** From the lower corner of {@code first} to the lower corner of {@code second}. */
    public static AABB box(BlockPos first, BlockPos second) {
        return new AABB(first.getX(), first.getY(), first.getZ(), second.getX(), second.getY(), second.getZ());
    }
}
