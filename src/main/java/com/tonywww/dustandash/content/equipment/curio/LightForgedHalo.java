package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.EquipmentConfig;
import com.tonywww.dustandash.platform.equipment.PlatformCurio;

/** Stronger and faster attacks; in the light a staff falls on the target, see {@link CurioCombat}. */
public final class LightForgedHalo extends PlatformCurio {
    public LightForgedHalo(Properties properties) {
        super(properties, "back");
    }

    @Override
    protected void addModifiers(Modifiers modifiers) {
        modifiers.add("attack_damage", Stat.ATTACK_DAMAGE, EquipmentConfig.CURIOS.lightHaloAttackDamageBonus.get(), true);
        modifiers.add("attack_speed", Stat.ATTACK_SPEED, EquipmentConfig.CURIOS.lightHaloAttackSpeedBonus.get(), false);
    }
}
