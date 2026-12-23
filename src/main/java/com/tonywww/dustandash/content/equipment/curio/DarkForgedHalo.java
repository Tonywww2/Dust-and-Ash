package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;
import net.minecraft.world.entity.LivingEntity;

/** More health, armor and night vision; in the dark it strikes back, see {@link CurioCombat}. */
public final class DarkForgedHalo extends PlatformCurio {
    public DarkForgedHalo(Properties properties) {
        super(properties, "back");
    }

    @Override
    protected void onWornTick(LivingEntity wearer) {
        if (!wearer.level().isClientSide() && wearer.tickCount % EquipmentConfig.CURIOS.darkHaloNightVisionIntervalTicks.get() == 0) {
            wearer.addEffect(StatusEffect.NIGHT_VISION.of(EquipmentConfig.CURIOS.darkHaloNightVisionDurationTicks.get(), 0, true, false));
        }
    }

    @Override
    protected void addModifiers(Modifiers modifiers) {
        modifiers.add("maximum_health", Stat.MAX_HEALTH, EquipmentConfig.CURIOS.darkHaloMaxHealthBonus.get(), true);
        modifiers.add("armor", Stat.ARMOR, EquipmentConfig.CURIOS.darkHaloArmorBonus.get(), true);
    }
}
