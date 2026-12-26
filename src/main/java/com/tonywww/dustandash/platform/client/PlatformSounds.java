package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.function.Predicate;
import java.util.function.UnaryOperator;
//? if forge {
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
//?} else {
/*import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
*///?}
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

/** The sounds the client is about to play, whoever has started them. */
public final class PlatformSounds {
    private PlatformSounds() {
    }

    /**
     * Plays the entry {@code name} returns in place of the mod's sound of that name, as loud and as high, if {@code sounds.json} has it.
     * If there is nothing in that entry, nothing is heard.
     */
    public static void redirect(UnaryOperator<String> name) {
        //? if forge {
        MinecraftForge.EVENT_BUS.addListener((PlaySoundEvent event) -> redirect(event, name));
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((PlaySoundEvent event) -> redirect(event, name));
        *///?}
    }

    /** Nothing is heard of the kinds for which {@code silent} says so, but for the sounds of the mod. Asked when a sound begins. */
    public static void silence(Predicate<SoundSource> silent) {
        //? if forge {
        MinecraftForge.EVENT_BUS.addListener((PlaySoundEvent event) -> silence(event, silent));
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((PlaySoundEvent event) -> silence(event, silent));
        *///?}
    }

    private static void silence(PlaySoundEvent event, Predicate<SoundSource> silent) {
        SoundInstance sound = event.getSound();
        if (sound != null && !id(sound).getNamespace().equals(ModInfo.MOD_ID) && silent.test(sound.getSource())) {
            event.setSound(null);
        }
    }

    //? if >=26.1 {
    /*private static Identifier id(SoundInstance sound) {
        return sound.getIdentifier();
    }
    *///?} else {
    private static ResourceLocation id(SoundInstance sound) {
        return sound.getLocation();
    }
    //?}

    private static void redirect(PlaySoundEvent event, UnaryOperator<String> name) {
        SoundInstance sound = event.getSound();
        if (sound == null) {
            return;
        }
        var id = id(sound);
        if (!id.getNamespace().equals(ModInfo.MOD_ID)) {
            return;
        }
        String own = id.getPath();
        String other = name.apply(own);
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        WeighedSoundEvents instead = other.equals(own) ? null : sounds.getSoundEvent(PlatformIdentifier.id(other));
        if (instead == null) {
            return;
        }
        if (instead.getWeight() == 0) {
            event.setSound(null);
            return;
        }
        // Its volume and pitch cannot be read before it knows its file.
        //? if >=26.4 {
        /*if (!sound.resolveAndSelectSound(sounds)) {
            return;
        }
        *///?} else {
        sound.resolve(sounds);
        //?}
        event.setSound(new SimpleSoundInstance(PlatformIdentifier.id(other), sound.getSource(), sound.getVolume(), sound.getPitch(),
            SoundInstance.createUnseededRandom(), sound.isLooping(), sound.getDelay(), sound.getAttenuation(), sound.getX(), sound.getY(), sound.getZ(), sound.isRelative()));
    }
}
