package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossSounds;
import com.tonywww.dustandash.content.boss.RiteEntity;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import com.tonywww.dustandash.content.boss.rules.RiteState.Stage;
import com.tonywww.dustandash.platform.client.PlatformView;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/** What is heard of a ritual. The drum is far below and gets closer with the steps, and whatever is done there is answered. */
final class RiteVoice {
    /** What is outside is heard again after so many beats, and the line after so many ticks: half as long as the sound is. */
    static final int VOID_BEATS = 4;
    private static final int LINE_TICKS = 24;
    /** When the heart beats after each beat of the drum. */
    private static final int HEART = 4;
    private static final int HEART_AGAIN = 7;
    /** From so far away nothing is heard of what has no place. */
    private static final double HEARD = 48;

    private RiteVoice() {
    }

    /** Once for each tick. {@code before} is how it was one tick ago, or the same if the player has only just seen the ritual. */
    static void tick(RiteEntity rite, RiteState state, RiteState before) {
        switch (state.stage()) {
            case PREPARING -> prepare(rite, state, before);
            case NAMED -> name(rite, state, before);
            case FIGHTING -> {
                if (before.stage() == Stage.NAMED) {
                    play(rite, BossSounds.RITE_COMES, 1, 1);
                }
            }
            case RETURNING -> {
                // If it was defeated, its own end is what is heard.
                if (before.stage() != Stage.RETURNING && !state.isWon()) {
                    play(rite, BossSounds.RITE_RETURN, 1, 1);
                }
            }
        }
    }

    private static void prepare(RiteEntity rite, RiteState state, RiteState before) {
        int steps = steps(state);
        if (isBeat(RiteState.BEAT, 0, state, before)) {
            play(rite, BossSounds.RITE_DRUMS.get((steps - 1) / 2), 1, 1);
        }
        if (isBeat(VOID_BEATS * RiteState.BEAT, 0, state, before)) {
            playEverywhere(rite.level(), rite.position(), BossSounds.VOID, 0.4 + 0.12 * steps);
        }
        if (state.bled() > 0 && isBeat(RiteState.BEAT, HEART, state, before)) {
            playEverywhere(rite.level(), rite.position(), BossSounds.RITE_HEART, 0.9);
        }
        if (state.bled() > 0 && isBeat(RiteState.BEAT, HEART_AGAIN, state, before)) {
            playEverywhere(rite.level(), rite.position(), BossSounds.RITE_HEART, 0.6);
        }
        if (isNow(RiteState.JOINS, state, before)) {
            play(rite, BossSounds.RITE_BEGIN, 1, 1);
        }
        if (isNow(RiteState.JOINED, state, before)) {
            play(rite, BossSounds.RITE_OPEN, 1, 1);
        }
        walk(rite, state, before);
        List<Integer> song = state.song();
        if (song.size() > before.song().size()) {
            play(rite, BossSounds.FLUTE, 0.7, BossVoice.NOTES[song.get(song.size() - 1)]);
        }
        for (int side = 0; side < RiteState.SIDES.size(); side++) {
            if (state.crystal(side) != 0 && before.crystal(side) == 0) {
                play(rite, state.crystal(side) == RiteState.LIGHT ? BossSounds.RITE_LIGHT : BossSounds.RITE_DARK, 0.5, 1);
            }
        }
        if (state.mergesFrom() > 0 && isNow(state.mergesFrom(), state, before)) {
            play(rite, BossSounds.RITE_MERGE, 0.7, 1);
        }
        if (state.bled() > before.bled() || state.left() < before.left()) {
            play(rite, BossSounds.RITE_BLOOD, 0.7, 1);
        }
        if (state.signs() > before.signs()) {
            play(rite, BossSounds.RITE_SIGNS.get(state.signs() - 1), 0.5, 1);
        }
    }

    /** The ground that is lifted next to the line, higher with each part, and the line where nobody has been. */
    private static void walk(RiteEntity rite, RiteState state, RiteState before) {
        int cleared = cleared(state);
        if (cleared > cleared(before)) {
            int sector = IntStream.range(0, RiteState.SECTORS).filter(i -> state.clearedAt(i) > 0 && before.clearedAt(i) == 0).findFirst().orElseThrow();
            play(rite.level(), atTheLine(rite, sector), BossSounds.RITE_LIFT, 1, 0.7 + 0.6 * cleared / RiteState.SECTORS);
        }
        if (cleared < RiteState.SECTORS && state.age() >= RiteState.JOINED && isBeat(LINE_TICKS, 0, state, before)) {
            Vec3 ear = PlatformView.eye();
            IntStream.range(0, RiteState.SECTORS).filter(sector -> state.clearedAt(sector) == 0).mapToObj(sector -> atTheLine(rite, sector))
                .min(Comparator.comparingDouble(ear::distanceToSqr)).ifPresent(at -> play(rite.level(), at, BossSounds.RITE_LINE, 1, 1));
        }
    }

    /** The middle of a part of the line, as high as the player is. */
    private static Vec3 atTheLine(RiteEntity rite, int sector) {
        double angle = (sector + 0.5) / RiteState.SECTORS * Math.PI * 2;
        return new Vec3(rite.getX() + Math.sin(angle) * BossMoves.ARENA, PlatformView.eye().y(), rite.getZ() + Math.cos(angle) * BossMoves.ARENA);
    }

    private static void name(RiteEntity rite, RiteState state, RiteState before) {
        if (before.stage() == Stage.PREPARING) {
            // The last sign takes what is still to be heard. Then there is nothing.
            Minecraft.getInstance().getSoundManager().stop(null, SoundSource.HOSTILE);
            play(rite, BossSounds.RITE_SIGNS.get(RiteState.SIGNS - 1), 1, 1);
            return;
        }
        int beat = state.stageAge() / RiteState.BEAT;
        if (beat == before.stageAge() / RiteState.BEAT || beat < RiteState.TAKEN_BEATS || beat >= RiteState.COMES) {
            return;
        }
        if (beat < RiteState.RING_FORMS) {
            play(rite, BossSounds.RITE_NAME.get(beat - RiteState.TAKEN_BEATS), 1, 1);
            return;
        }
        play(rite, BossSounds.DRUM, 0.7, 0.8);
        if (beat == RiteState.RING_FORMS) {
            play(rite, BossSounds.RITE_RING, 1, 1);
        }
    }

    /** Every so many ticks, {@code late} ticks after the first. The clock may leave a tick out if the server was slow, but no beat is lost. */
    private static boolean isBeat(int ticks, int late, RiteState state, RiteState before) {
        return Math.floorDiv(state.age() - late, ticks) > Math.floorDiv(before.age() - late, ticks);
    }

    private static boolean isNow(int age, RiteState state, RiteState before) {
        return before.age() < age && state.age() >= age;
    }

    private static int cleared(RiteState state) {
        return (int) IntStream.range(0, RiteState.SECTORS).filter(sector -> state.clearedAt(sector) > 0).count();
    }

    /** How far the steps before the name are, from 1 to 6. */
    private static int steps(RiteState state) {
        return 1 + (int) Math.round(5 * state.progress());
    }

    private static void play(RiteEntity rite, Supplier<SoundEvent> sound, double volume, double pitch) {
        play(rite.level(), rite.position().add(0, 2, 0), sound, volume * BossSounds.LOUD, pitch);
    }

    private static void play(Level level, Vec3 at, Supplier<SoundEvent> sound, double volume, double pitch) {
        level.playLocalSound(at.x(), at.y(), at.z(), sound.get(), SoundSource.HOSTILE, (float) volume, (float) pitch, false);
    }

    /** Plays what does not come from anywhere, as loud for everyone around {@code middle}, and less from far away. */
    static void playEverywhere(Level level, Vec3 middle, Supplier<SoundEvent> sound, double volume) {
        Vec3 ear = PlatformView.eye();
        double near = 1 - ear.distanceTo(middle) / HEARD;
        if (near > 0) {
            play(level, ear, sound, volume * Math.min(1, near * 2), 1);
        }
    }
}
