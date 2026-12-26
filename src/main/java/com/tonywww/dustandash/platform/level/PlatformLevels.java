package com.tonywww.dustandash.platform.level;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.1 {
/*import net.minecraft.util.ARGB;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
*///?} else {
import net.minecraft.world.level.storage.ServerLevelData;
import org.joml.Vector3f;
//?}

/** World operations that differ between the nodes. */
public final class PlatformLevels {
    private PlatformLevels() {
    }

    /** The lowest block height. */
    public static int minY(LevelHeightAccessor level) {
        //? if >=26.1 {
        /*return level.getMinY();
        *///?} else {
        return level.getMinBuildHeight();
        //?}
    }

    /**
     * Puts another block in a place as if it had always been there: nothing drops, no neighbour changes its form, and the old block does
     * nothing about it.
     */
    public static void swap(ServerLevel level, BlockPos pos, BlockState state) {
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
        // The older versions ask the old block what else has to go, unless a piston moves it; the newer ones only ask it then.
        //? if <26.1 {
        flags |= Block.UPDATE_MOVE_BY_PISTON;
        //?}
        level.setBlock(pos, state, flags);
    }

    /** Starts or stops the rain. Only the overworld keeps the weather; in other dimensions nothing changes. */
    public static void setRain(ServerLevel level, boolean raining) {
        //? if >=26.1 {
        /*if (level == level.getServer().overworld()) {
            level.getServer().getWeatherData().setRaining(raining);
        }
        *///?} else {
        level.getLevelData().setRaining(raining);
        //?}
    }

    /** Ticks until the rain changes. Only counts in the overworld, as {@link #setRain}. */
    public static void setRainTime(ServerLevel level, int ticks) {
        //? if >=26.1 {
        /*if (level == level.getServer().overworld()) {
            level.getServer().getWeatherData().setRainTime(ticks);
        }
        *///?} else {
        if (level.getLevelData() instanceof ServerLevelData data) {
            data.setRainTime(ticks);
        }
        //?}
    }

    /** A blast that hurts and pushes entities. Blocks stay, and sound and particles are the caller's part. */
    public static void blast(ServerLevel level, Entity source, double x, double y, double z, float power) {
        //? if >=26.1 {
        /*new ServerExplosion(level, source, null, null, new Vec3(x, y, z), power, false, Explosion.BlockInteraction.KEEP).explode();
        *///?} else {
        new Explosion(level, source, x, y, z, power, true, Explosion.BlockInteraction.KEEP).explode();
        //?}
    }

    /** Dust particles in the colour (0 to 1 per channel). */
    public static DustParticleOptions dust(float red, float green, float blue, float scale) {
        //? if >=26.1 {
        /*return new DustParticleOptions(ARGB.colorFromFloat(1.0F, red, green, blue) & 0xFFFFFF, scale);
        *///?} else {
        return new DustParticleOptions(new Vector3f(red, green, blue), scale);
        //?}
    }
}
