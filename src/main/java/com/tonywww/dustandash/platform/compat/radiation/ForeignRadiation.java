package com.tonywww.dustandash.platform.compat.radiation;

import com.tonywww.dustandash.content.reactor.radiation.RadiationHandler;
import com.tonywww.dustandash.core.ModInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/**
 * The radiation of another mod. It is called by reflection: these mods do not exist for every version, and the build does not need them.
 * If one of them has changed and cannot be called any more, the log says so once, and the mod's own radioactivity takes over.
 */
abstract class ForeignRadiation implements RadiationHandler {
    private final String name;
    private boolean found;
    private boolean broken;

    ForeignRadiation(String name) {
        this.name = name;
    }

    /** Looks up what is called in the other mod. Not before the first use, when both mods are ready. */
    abstract void find() throws ReflectiveOperationException;

    /** Returns whether the other mod takes care of it. */
    abstract boolean tell(LivingEntity target, double amount) throws ReflectiveOperationException;

    /** Returns whether the other mod takes care of it. */
    boolean tell(ServerLevel level, BlockPos pos, double amount) throws ReflectiveOperationException {
        return false;
    }

    @Override
    public final boolean expose(LivingEntity target, double amount) {
        return call(() -> tell(target, amount));
    }

    @Override
    public final boolean pollute(ServerLevel level, BlockPos pos, double amount) {
        return call(() -> tell(level, pos, amount));
    }

    private boolean call(Call call) {
        if (broken) {
            return false;
        }
        try {
            if (!found) {
                find();
                found = true;
            }
            return call.run();
        } catch (ReflectiveOperationException | LinkageError | ClassCastException problem) {
            broken = true;
            ModInfo.LOGGER.warn("Dust and Ash cannot use the radiation of {}", name, problem);
            return false;
        }
    }

    @FunctionalInterface
    private interface Call {
        boolean run() throws ReflectiveOperationException;
    }
}
