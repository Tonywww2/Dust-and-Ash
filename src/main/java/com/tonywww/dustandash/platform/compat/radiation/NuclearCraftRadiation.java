package com.tonywww.dustandash.platform.compat.radiation;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
//? if forge {
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.capabilities.Capability;

import java.lang.reflect.Field;
//?} else {
/*import net.neoforged.neoforge.attachment.AttachmentType;

import java.util.function.Supplier;
*///?}
import java.lang.reflect.Method;

/**
 * The radiation of NuclearCraft: Neoteric. For 1.20.1 it is a part of the mod and only knows the dose of players, later it is the mod
 * Nuclear Radiation, which knows the dose of every creature.
 */
public final class NuclearCraftRadiation extends ForeignRadiation {
    //? if forge {
    public static final String MOD = "nuclearcraft";
    private static final String DATA = "igentuman.nc.radiation.data.";
    private static final double UNITS_PER_SIEVERT = 1.0E7;

    private Capability<?> dose;
    private Method get;
    private Method set;
    private Object config;
    private Field enabled;
    //?} else {
    /*public static final String MOD = "nuclear_radiation";
    private static final String MAIN = "igentuman.nr.";

    private Supplier<?> dose;
    private Method add;
    private Method isEnabled;
    *///?}

    public NuclearCraftRadiation() {
        super("NuclearCraft");
    }

    @Override
    void find() throws ReflectiveOperationException {
        //? if forge {
        dose = (Capability<?>) Class.forName(DATA + "PlayerRadiationProvider").getField("PLAYER_RADIATION").get(null);
        Class<?> type = Class.forName(DATA + "IPlayerRadiationCapability");
        get = type.getMethod("getRadiation");
        set = type.getMethod("setRadiation", long.class);
        config = Class.forName("igentuman.nc.handler.config.RadiationConfig").getField("RADIATION_CONFIG").get(null);
        enabled = config.getClass().getField("ENABLED");
        //?} else {
        /*dose = (Supplier<?>) Class.forName(MAIN + "radiation.storage.NRAttachments").getField("ENTITY_RADIATION").get(null);
        add = Class.forName(MAIN + "radiation.storage.EntityRadiationData").getMethod("addSv", double.class);
        isEnabled = Class.forName(MAIN + "config.RadiationConfig").getMethod("masterEnabled");
        *///?}
    }

    @Override
    boolean tell(LivingEntity target, double amount) throws ReflectiveOperationException {
        double sievert = amount * ReactorConfig.RAYS.nuclearCraftDose();
        //? if forge {
        if (!(target instanceof Player player) || !(boolean) ((ForgeConfigSpec.ConfigValue<?>) enabled.get(config)).get()) {
            return false;
        }
        Object data = player.getCapability(dose).resolve().orElse(null);
        if (data == null) {
            return false;
        }
        if (!player.isCreative()) {
            set.invoke(data, (long) get.invoke(data) + Math.round(sievert * UNITS_PER_SIEVERT));
        }
        //?} else {
        /*if (!(boolean) isEnabled.invoke(null)) {
            return false;
        }
        if (!(target instanceof Player player) || !player.isCreative()) {
            add.invoke(target.getData((AttachmentType<?>) dose.get()), sievert);
        }
        *///?}
        return true;
    }
}
