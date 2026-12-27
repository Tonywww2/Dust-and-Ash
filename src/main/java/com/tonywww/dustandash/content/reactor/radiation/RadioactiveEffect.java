package com.tonywww.dustandash.content.reactor.radiation;

import com.tonywww.dustandash.content.reactor.ReactorConfig;
import com.tonywww.dustandash.platform.entity.PlatformEffect;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Hurts from time to time. That whoever has it heals less is in {@link Radioactivity}. */
final class RadioactiveEffect extends PlatformEffect {
    private static final int COLOR = 0xBD8A2C;
    private static final int INTERVAL = 60;

    RadioactiveEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    protected boolean actsAt(int ticksLeft, int amplifier) {
        return ticksLeft % INTERVAL == 0;
    }

    @Override
    protected void act(LivingEntity target, int amplifier) {
        float damage = (float) (ReactorConfig.RAYS.radiationDamage() * (amplifier + 1));
        if (damage > 0) {
            PlatformEntities.hurt(target, PlatformEntities.damage(target.level(), Radioactivity.DAMAGE, null, null), damage);
        }
    }
}
