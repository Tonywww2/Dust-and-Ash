package com.tonywww.dustandash.content.illumiarm;

import com.tonywww.dustandash.core.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** What Illumiarms sound like. */
public final class IllumiarmSounds {
    public static final Supplier<SoundEvent> BEAM = ModSounds.register("item.illumiarm.beam");
    public static final Supplier<SoundEvent> SWING = ModSounds.register("item.illumiarm.swing");
    public static final Supplier<SoundEvent> SKILL = ModSounds.register("item.illumiarm.skill");
    public static final Supplier<SoundEvent> BLOOM = ModSounds.register("item.illumiarm.bloom");
    /** The form changes, or a part is put on or taken off. */
    public static final Supplier<SoundEvent> SWITCH = ModSounds.register("item.illumiarm.switch");
    /** Two elements meet. */
    public static final Supplier<SoundEvent> REACTION = ModSounds.register("item.illumiarm.reaction");
    /** A circle of light, and what else petals do. */
    public static final Supplier<SoundEvent> RING = ModSounds.register("item.illumiarm.ring");
    /** Too much light. */
    public static final Supplier<SoundEvent> OVEREXPOSED = ModSounds.register("item.illumiarm.overexposed");

    private IllumiarmSounds() {
    }

    static void bootstrap() {
    }
}
