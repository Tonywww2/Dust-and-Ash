package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.core.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** What the utilities and weapons sound like. */
public final class EquipmentSounds {
    public static final Supplier<SoundEvent> ROCK_SOLID = ModSounds.register("item.rock_solid");
    public static final Supplier<SoundEvent> INDESTRUCTIBLE = ModSounds.register("item.indestructible");
    public static final Supplier<SoundEvent> GALE_LEAP = ModSounds.register("item.gale_otaijutsu.leap");
    public static final Supplier<SoundEvent> SUNBURN_EXPLODE = ModSounds.register("item.sunburn_mega_sword.explode");

    /** The circle that gains the first, second and third charge. */
    public static final Supplier<SoundEvent> BLOOD_SWING_1 = ModSounds.register("item.lord_of_blood.swing_1");
    public static final Supplier<SoundEvent> BLOOD_SWING_2 = ModSounds.register("item.lord_of_blood.swing_2");
    public static final Supplier<SoundEvent> BLOOD_SWING_3 = ModSounds.register("item.lord_of_blood.swing_3");
    /** A hit uses up all charges. */
    public static final Supplier<SoundEvent> BLOOD_SPEND = ModSounds.register("item.lord_of_blood.spend");
    /** It cannot hold another charge. */
    public static final Supplier<SoundEvent> BLOOD_FULL = ModSounds.register("item.lord_of_blood.full");

    public static final Supplier<SoundEvent> LIGHTNING_SHOOT = ModSounds.register("item.white_lightning.shoot");
    /** A shot, a hit and the release of the released sword, and the loss of its last charge. */
    public static final Supplier<SoundEvent> LIGHTNING_SHOOT_POWERFUL = ModSounds.register("item.white_lightning.shoot_powerful");
    public static final Supplier<SoundEvent> LIGHTNING_HIT = ModSounds.register("item.white_lightning.hit");
    public static final Supplier<SoundEvent> LIGHTNING_RELEASE = ModSounds.register("item.white_lightning.release");
    public static final Supplier<SoundEvent> LIGHTNING_EXPIRE = ModSounds.register("item.white_lightning.expire");
    /** The hit that gains charges. */
    public static final Supplier<SoundEvent> LIGHTNING_STRIKE = ModSounds.register("item.white_lightning.strike");
    /** Not enough charges. */
    public static final Supplier<SoundEvent> LIGHTNING_EMPTY = ModSounds.register("item.white_lightning.empty");

    /** The outside opens around someone, and strikes everyone in it. */
    public static final Supplier<SoundEvent> OUTSIDE_OPENS = ModSounds.register("item.outside_rift.open");
    public static final Supplier<SoundEvent> OUTSIDE_STRIKES = ModSounds.register("item.outside_rift.strike");

    private EquipmentSounds() {
    }

    static void bootstrap() {
    }
}
