package com.tonywww.dustandash.content.reactor.beam;

import com.tonywww.dustandash.content.reactor.ReactorConfig;

import java.util.function.DoubleSupplier;

/** What a neutron container is lined with. It decides how long the neutrons inside last. */
public enum ContainerGrade {
    PLAIN(() -> ReactorConfig.NEUTRONS.halfLife()),
    /** Light keeps things in their shape, and neutrons as well. */
    LIGHT(() -> ReactorConfig.NEUTRONS.halfLifeInLight()),
    /** What has no shape cannot lose it. */
    VOID(() -> 0);

    private static final int TICKS_PER_MINUTE = 1200;

    private final DoubleSupplier halfLife;

    ContainerGrade(DoubleSupplier halfLife) {
        this.halfLife = halfLife;
    }

    /** In minutes; 0 if the neutrons do not decay at all. */
    public double halfLife() {
        return halfLife.getAsDouble();
    }

    /** The part of the neutrons that decays within {@code ticks}. */
    public double decay(long ticks) {
        double halfLife = halfLife();
        return halfLife <= 0 || ticks <= 0 ? 0 : 1 - Math.pow(2, -ticks / (halfLife * TICKS_PER_MINUTE));
    }
}
