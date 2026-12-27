package com.tonywww.dustandash.content.reactor;

import com.tonywww.dustandash.core.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** What rays of neutrons sound like. */
public final class ReactorSounds {
    /** A ray starts, goes on for another strike, and ends. */
    public static final Supplier<SoundEvent> RAY_START = ModSounds.register("item.neutron_ray.start");
    public static final Supplier<SoundEvent> RAY_HUM = ModSounds.register("item.neutron_ray.hum");
    public static final Supplier<SoundEvent> RAY_STOP = ModSounds.register("item.neutron_ray.stop");
    /** The gun has too few neutrons for a strike. */
    public static final Supplier<SoundEvent> RAY_GUN_EMPTY = ModSounds.register("item.neutron_ray_gun.empty");
    /** A plugin goes into the gun or out of it. */
    public static final Supplier<SoundEvent> RAY_GUN_PLUGIN = ModSounds.register("item.neutron_ray_gun.plugin");

    private ReactorSounds() {
    }

    static void bootstrap() {
    }
}
