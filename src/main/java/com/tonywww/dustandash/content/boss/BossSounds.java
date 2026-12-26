package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.core.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;

import java.util.List;
import java.util.function.Supplier;

/** What the boss and the ritual that calls it sound like. */
public final class BossSounds {
    /** Loud enough for the whole arena and some way around it. */
    public static final float LOUD = 3;

    /** Every beat. */
    public static final Supplier<SoundEvent> DRUM = sound("drum");
    /** A beat that is missing because a part of its name is gone. */
    public static final Supplier<SoundEvent> HOLLOW = sound("hollow");
    /** Every beat that warns, higher each time. */
    public static final Supplier<SoundEvent> WARNING = sound("warning");
    public static final Supplier<SoundEvent> STRIKE = sound("strike");
    /** The flutes around its throne. They have five notes and are more out of tune with every phase. */
    public static final Supplier<SoundEvent> FLUTE = sound("flute");
    public static final Supplier<SoundEvent> HURT = sound("hurt");
    public static final Supplier<SoundEvent> DEATH = sound("death");
    /** What is outside while nothing happens. It starts and ends without being noticed, so that one goes over into the next. */
    public static final Supplier<SoundEvent> VOID = sound("void");

    /** The altar becomes one. It gets louder for as long as that takes. */
    public static final Supplier<SoundEvent> RITE_BEGIN = rite("begin");
    /** The white line breaks open. */
    public static final Supplier<SoundEvent> RITE_OPEN = rite("open");
    /** The line where nobody has walked yet. Like {@link #VOID}, one goes over into the next. */
    public static final Supplier<SoundEvent> RITE_LINE = rite("line");
    /** A part of the ground is lifted. */
    public static final Supplier<SoundEvent> RITE_LIFT = rite("lift");
    /** The drum while it is still far away, and closer, and right below. */
    public static final List<Supplier<SoundEvent>> RITE_DRUMS = List.of(rite("drum_1"), rite("drum_2"), rite("drum_3"));
    public static final Supplier<SoundEvent> RITE_LIGHT = rite("light");
    public static final Supplier<SoundEvent> RITE_DARK = rite("dark");
    /** Light and dark slide towards each other and become one. */
    public static final Supplier<SoundEvent> RITE_MERGE = rite("merge");
    public static final Supplier<SoundEvent> RITE_BLOOD = rite("blood");
    public static final Supplier<SoundEvent> RITE_HEART = rite("heart");
    /** One for each sign. With the last one all sound is gone. */
    public static final List<Supplier<SoundEvent>> RITE_SIGNS = List.of(rite("sign_1"), rite("sign_2"), rite("sign_3"), rite("sign_4"));
    /** Its name, one beat for each part. */
    public static final List<Supplier<SoundEvent>> RITE_NAME = List.of(rite("name_1"), rite("name_2"), rite("name_3"), rite("name_4"));
    /** The ring forms and closes; as long as that takes. */
    public static final Supplier<SoundEvent> RITE_RING = rite("ring");
    public static final Supplier<SoundEvent> RITE_COMES = rite("comes");
    public static final Supplier<SoundEvent> RITE_RETURN = rite("return");

    /** An {@link Imprint} is put down, and taken away. */
    public static final Supplier<SoundEvent> IMPRINT_STANDS = ModSounds.register("item.shape_imprint.place");
    public static final Supplier<SoundEvent> IMPRINT_TAKEN = ModSounds.register("item.shape_imprint.take");

    private BossSounds() {
    }

    static void bootstrap() {
    }

    private static Supplier<SoundEvent> sound(String name) {
        return ModSounds.register("boss." + name);
    }

    private static Supplier<SoundEvent> rite(String name) {
        return ModSounds.register("rite." + name);
    }
}
