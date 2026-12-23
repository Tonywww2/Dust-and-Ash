package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.platform.PlatformRegistry;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.function.Supplier;

/** Particles of the combat equipment. */
public final class EquipmentParticles {
    /** Drawn as a line between a Dark Forged Halo's wearer and the target. */
    public static final Supplier<SimpleParticleType> DARK_SMOKE = PlatformRegistry.particle("dark_smoke");

    private EquipmentParticles() {
    }

    static void bootstrap() {
    }
}
