package com.tonywww.dustandash.content.machine;

import com.tonywww.dustandash.core.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;

import java.util.List;
import java.util.function.Supplier;

/** What the machines sound like. */
public final class MachineSounds {
    public static final Supplier<SoundEvent> ASH_COLLECTOR_COLLECT = ModSounds.register("block.ash_collector.collect");
    public static final Supplier<SoundEvent> CENTRIFUGE_FINISH = ModSounds.register("block.centrifuge.finish");
    public static final Supplier<SoundEvent> IONIZER_FINISH = ModSounds.register("block.ionizer.finish");
    public static final Supplier<SoundEvent> MILLING_MACHINE_FINISH = ModSounds.register("block.milling_machine.finish");
    public static final Supplier<SoundEvent> INTEGRATED_BLOCK_COLLECT = ModSounds.register("block.integrated_block.collect");
    /** Crafting in an integrated block without frames and with one, two and three kinds of them. */
    public static final List<Supplier<SoundEvent>> INTEGRATED_BLOCK_CRAFT = List.of(
        ModSounds.register("block.integrated_block.craft_0"), ModSounds.register("block.integrated_block.craft_1"),
        ModSounds.register("block.integrated_block.craft_2"), ModSounds.register("block.integrated_block.craft_3"));

    private MachineSounds() {
    }

    static void bootstrap() {
    }
}
