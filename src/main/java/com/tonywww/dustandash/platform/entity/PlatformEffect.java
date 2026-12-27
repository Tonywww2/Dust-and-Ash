package com.tonywww.dustandash.platform.entity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
//? if >=26.1 {
/*import net.minecraft.server.level.ServerLevel;
*///?}

/** Base of the mod's own status effects. */
public abstract class PlatformEffect extends MobEffect {
    protected PlatformEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    /** Whether {@link #act} runs in a tick, seen from the end of the effect. */
    protected abstract boolean actsAt(int ticksLeft, int amplifier);

    /** What the effect does. Only on the server. */
    protected abstract void act(LivingEntity target, int amplifier);

    /** This effect for {@code ticks}; amplifier 0 is level I. */
    public MobEffectInstance of(int ticks, int amplifier) {
        //? if forge {
        return new MobEffectInstance(this, ticks, amplifier);
        //?} else {
        /*return new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(this), ticks, amplifier);
        *///?}
    }

    /** For how many more ticks {@code target} has the effect; 0 if it has not. */
    public int left(LivingEntity target) {
        //? if forge {
        MobEffectInstance now = target.getEffect(this);
        //?} else {
        /*MobEffectInstance now = target.getEffect(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(this));
        *///?}
        return now == null ? 0 : now.isInfiniteDuration() ? Integer.MAX_VALUE : now.getDuration();
    }

    //? if forge {
    @Override
    public boolean isDurationEffectTick(int ticksLeft, int amplifier) {
        return actsAt(ticksLeft, amplifier);
    }

    @Override
    public void applyEffectTick(LivingEntity target, int amplifier) {
        if (!target.level().isClientSide()) {
            act(target, amplifier);
        }
    }
    //?} else {
    /*@Override
    public boolean shouldApplyEffectTickThisTick(int ticksLeft, int amplifier) {
        return actsAt(ticksLeft, amplifier);
    }
    *///?}

    //? if neoforge && <26.1 {
    /*@Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        if (!target.level().isClientSide()) {
            act(target, amplifier);
        }
        return true;
    }
    *///?}

    //? if >=26.1 {
    /*@Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity target, int amplifier) {
        act(target, amplifier);
        return true;
    }
    *///?}
}
