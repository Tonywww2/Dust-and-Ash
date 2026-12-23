package com.tonywww.dustandash.platform.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

/** A living entity is about to take damage ({@link PlatformEntityEvents}). */
public final class DamageEvent {
    private final LivingEntity entity;
    private final DamageSource source;
    private final DoubleSupplier amount;
    private final DoubleConsumer setAmount;
    private final Consumer<Boolean> cancel;

    DamageEvent(LivingEntity entity, DamageSource source, DoubleSupplier amount, DoubleConsumer setAmount, Consumer<Boolean> cancel) {
        this.entity = entity;
        this.source = source;
        this.amount = amount;
        this.setAmount = setAmount;
        this.cancel = cancel;
    }

    public LivingEntity entity() {
        return entity;
    }

    public DamageSource source() {
        return source;
    }

    public float amount() {
        return (float) amount.getAsDouble();
    }

    /** Changes the damage. Only counts in {@link PlatformEntityEvents#onDamage}. */
    public void setAmount(float value) {
        setAmount.accept(value);
    }

    /** Prevents the damage altogether. Only counts in {@link PlatformEntityEvents#onAttack}. */
    public void cancel() {
        cancel.accept(true);
    }
}
