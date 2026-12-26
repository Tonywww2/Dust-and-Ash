package com.tonywww.dustandash.platform.entity;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** The vanilla effects the mod gives, under the names players see. Their constants and types differ between the nodes. */
//? if forge {
public enum StatusEffect {
    SPEED(MobEffects.MOVEMENT_SPEED),
    SLOWNESS(MobEffects.MOVEMENT_SLOWDOWN),
    HASTE(MobEffects.DIG_SPEED),
    STRENGTH(MobEffects.DAMAGE_BOOST),
    JUMP_BOOST(MobEffects.JUMP),
    REGENERATION(MobEffects.REGENERATION),
    RESISTANCE(MobEffects.DAMAGE_RESISTANCE),
    FIRE_RESISTANCE(MobEffects.FIRE_RESISTANCE),
    WATER_BREATHING(MobEffects.WATER_BREATHING),
    NIGHT_VISION(MobEffects.NIGHT_VISION),
    WEAKNESS(MobEffects.WEAKNESS),
    POISON(MobEffects.POISON),
    WITHER(MobEffects.WITHER),
    ABSORPTION(MobEffects.ABSORPTION),
    SATURATION(MobEffects.SATURATION),
    LUCK(MobEffects.LUCK),
    DOLPHINS_GRACE(MobEffects.DOLPHINS_GRACE);

    private final MobEffect effect;

    StatusEffect(MobEffect effect) {
        this.effect = effect;
    }
//?}
//? if neoforge && <26.1 {
/*public enum StatusEffect {
    SPEED(MobEffects.MOVEMENT_SPEED),
    SLOWNESS(MobEffects.MOVEMENT_SLOWDOWN),
    HASTE(MobEffects.DIG_SPEED),
    STRENGTH(MobEffects.DAMAGE_BOOST),
    JUMP_BOOST(MobEffects.JUMP),
    REGENERATION(MobEffects.REGENERATION),
    RESISTANCE(MobEffects.DAMAGE_RESISTANCE),
    FIRE_RESISTANCE(MobEffects.FIRE_RESISTANCE),
    WATER_BREATHING(MobEffects.WATER_BREATHING),
    NIGHT_VISION(MobEffects.NIGHT_VISION),
    WEAKNESS(MobEffects.WEAKNESS),
    POISON(MobEffects.POISON),
    WITHER(MobEffects.WITHER),
    ABSORPTION(MobEffects.ABSORPTION),
    SATURATION(MobEffects.SATURATION),
    LUCK(MobEffects.LUCK),
    DOLPHINS_GRACE(MobEffects.DOLPHINS_GRACE);

    private final Holder<MobEffect> effect;

    StatusEffect(Holder<MobEffect> effect) {
        this.effect = effect;
    }
*///?}
//? if >=26.1 {
/*public enum StatusEffect {
    SPEED(MobEffects.SPEED),
    SLOWNESS(MobEffects.SLOWNESS),
    HASTE(MobEffects.HASTE),
    STRENGTH(MobEffects.STRENGTH),
    JUMP_BOOST(MobEffects.JUMP_BOOST),
    REGENERATION(MobEffects.REGENERATION),
    RESISTANCE(MobEffects.RESISTANCE),
    FIRE_RESISTANCE(MobEffects.FIRE_RESISTANCE),
    WATER_BREATHING(MobEffects.WATER_BREATHING),
    NIGHT_VISION(MobEffects.NIGHT_VISION),
    WEAKNESS(MobEffects.WEAKNESS),
    POISON(MobEffects.POISON),
    WITHER(MobEffects.WITHER),
    ABSORPTION(MobEffects.ABSORPTION),
    SATURATION(MobEffects.SATURATION),
    LUCK(MobEffects.LUCK),
    DOLPHINS_GRACE(MobEffects.DOLPHINS_GRACE);

    private final Holder<MobEffect> effect;

    StatusEffect(Holder<MobEffect> effect) {
        this.effect = effect;
    }
*///?}

    /** The effect for {@code ticks}; amplifier 0 is level I. */
    public MobEffectInstance of(int ticks, int amplifier) {
        return new MobEffectInstance(effect, ticks, amplifier);
    }

    /** The effect with the fainter particles of a beacon ({@code ambient}) or without particles. */
    public MobEffectInstance of(int ticks, int amplifier, boolean ambient, boolean particles) {
        return new MobEffectInstance(effect, ticks, amplifier, ambient, particles);
    }

    /** For how many more ticks the entity has the effect; 0 if it has not, and as many as there are if it never ends. */
    public int left(LivingEntity entity) {
        MobEffectInstance now = entity.getEffect(effect);
        return now == null ? 0 : now.isInfiniteDuration() ? Integer.MAX_VALUE : now.getDuration();
    }

    public void remove(LivingEntity entity) {
        entity.removeEffect(effect);
    }

    /** Every effect of a tag, in a new list. */
    public static List<Holder<MobEffect>> tagged(Level level, TagKey<MobEffect> tag) {
        //? if >=26.1 {
        /*return level.registryAccess().lookupOrThrow(Registries.MOB_EFFECT).get(tag)
            .map(effects -> new ArrayList<>(effects.stream().toList())).orElseGet(ArrayList::new);
        *///?} else {
        return level.registryAccess().registryOrThrow(Registries.MOB_EFFECT).getTag(tag)
            .map(effects -> new ArrayList<>(effects.stream().toList())).orElseGet(ArrayList::new);
        //?}
    }

    /** An effect of {@link #tagged} for {@code ticks}; amplifier 0 is level I. */
    public static MobEffectInstance of(Holder<MobEffect> effect, int ticks, int amplifier) {
        //? if forge {
        return new MobEffectInstance(effect.value(), ticks, amplifier);
        //?} else {
        /*return new MobEffectInstance(effect, ticks, amplifier);
        *///?}
    }
}
