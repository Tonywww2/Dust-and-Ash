package com.tonywww.dustandash.platform.item;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.jetbrains.annotations.Nullable;
//? if >=26.4 {
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///?} else {
import net.minecraft.world.level.block.SoundType;
//?}

/** Block properties and block lookup that differ between the nodes. */
public final class PlatformBlocks {
    private PlatformBlocks() {
    }

    /** New properties with everything {@code block} has. */
    public static BlockBehaviour.Properties copy(Block block) {
        //? if forge {
        return BlockBehaviour.Properties.copy(block);
        //?} else {
        /*return BlockBehaviour.Properties.ofFullCopy(block);
        *///?}
    }

    /** Entities walk through the block. */
    public static BlockBehaviour.Properties noCollision(BlockBehaviour.Properties properties) {
        //? if >=26.1 {
        /*return properties.noCollision();
        *///?} else {
        return properties.noCollission();
        //?}
    }

    /** No piston moves the block. */
    public static BlockBehaviour.Properties immovable(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        /*return properties.pushReaction(PushReaction.IMMOVEABLE);
        *///?} else {
        return properties.pushReaction(PushReaction.BLOCK);
        //?}
    }

    /** The vanilla sounds the mod's blocks use. */
    public enum Sound {
        WOOD, STONE
    }

    /** The sounds of walking on, placing and breaking the block. */
    public static BlockBehaviour.Properties sound(BlockBehaviour.Properties properties, Sound sound) {
        //? if >=26.4 {
        /*return properties.sound(sound == Sound.WOOD ? BlockSoundSets.WOOD : BlockSoundSets.STONE);
        *///?} else {
        return properties.sound(sound == Sound.WOOD ? SoundType.WOOD : SoundType.STONE);
        //?}
    }

    /** Plays the sound that the block at {@code pos} makes when it is placed, for everyone near. */
    public static void playPlaceSound(Level level, BlockPos pos, float volume, float pitch) {
        BlockState state = level.getBlockState(pos);
        //? if >=26.4 {
        /*state.getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, pos, sound.value(), SoundSource.BLOCKS, volume, pitch));
        *///?} else {
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, volume, pitch);
        //?}
    }

    /** {@code namespace:path} of a registered block. */
    public static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    /** The block registered as {@code id}, or {@code null}. */
    @Nullable
    public static Block byId(String id) {
        var key = PlatformIdentifier.tryParse(id);
        if (key == null || !BuiltInRegistries.BLOCK.containsKey(key)) {
            return null;
        }
        //? if >=26.1 {
        /*return BuiltInRegistries.BLOCK.getValue(key);
        *///?} else {
        return BuiltInRegistries.BLOCK.get(key);
        //?}
    }
}
