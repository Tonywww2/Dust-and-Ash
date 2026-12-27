package com.tonywww.dustandash.platform.compat.radiation;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
//? if forge {
import net.minecraft.core.Vec3i;

import java.lang.reflect.Constructor;
//?}
import java.lang.reflect.Method;

/** Mekanism knows the dose of every creature, and places that radiate. */
public final class MekanismRadiation extends ForeignRadiation {
    public static final String MOD = "mekanism";
    private static final String API = "mekanism.api.";
    /** Every place is remembered by itself, so strikes close to each other count for the same one. */
    private static final int GRID = 4;

    private Object manager;
    private Method isEnabled;
    private Method exposeCreature;
    private Method exposePlace;
    //? if forge {
    private Constructor<?> place;
    //?}

    public MekanismRadiation() {
        super("Mekanism");
    }

    @Override
    void find() throws ReflectiveOperationException {
        Class<?> type = Class.forName(API + "radiation.IRadiationManager");
        manager = type.getField("INSTANCE").get(null);
        isEnabled = type.getMethod("isRadiationEnabled");
        exposeCreature = type.getMethod("radiate", LivingEntity.class, double.class);
        //? if forge {
        Class<?> coordinate = Class.forName(API + "Coord4D");
        place = coordinate.getConstructor(Vec3i.class, Level.class);
        exposePlace = type.getMethod("radiate", coordinate, double.class);
        //?} else {
        /*exposePlace = type.getMethod("radiate", Level.class, BlockPos.class, double.class);
        *///?}
    }

    @Override
    boolean tell(LivingEntity target, double amount) throws ReflectiveOperationException {
        if (isOff()) {
            return false;
        }
        exposeCreature.invoke(manager, target, dose(amount));
        return true;
    }

    @Override
    boolean tell(ServerLevel level, BlockPos pos, double amount) throws ReflectiveOperationException {
        if (isOff()) {
            return false;
        }
        BlockPos middle = new BlockPos(middle(pos.getX()), middle(pos.getY()), middle(pos.getZ()));
        //? if forge {
        exposePlace.invoke(manager, place.newInstance(middle, level), dose(amount));
        //?} else {
        /*exposePlace.invoke(manager, level, middle, dose(amount));
        *///?}
        return true;
    }

    private boolean isOff() throws ReflectiveOperationException {
        return !(boolean) isEnabled.invoke(manager);
    }

    private static double dose(double amount) {
        return amount * ReactorConfig.RAYS.mekanismDose();
    }

    private static int middle(int coordinate) {
        return Math.floorDiv(coordinate, GRID) * GRID + GRID / 2;
    }
}
