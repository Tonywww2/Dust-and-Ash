package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.BossSounds;
import com.tonywww.dustandash.content.boss.client.BossClient.Frame;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/** What is heard of the fight: a drum on each beat, a note that gets higher while it warns, the blow, flutes that nobody plays, and what is outside. */
final class BossVoice {
    /** Earth, metal, wood, fire and water as the flutes play them; the first one belongs to a body that leans nowhere. */
    static final double[] NOTES = {0, 0.891, 0.794, 1.189, 0.707, 1.059};
    /** By how many hundredths of a semitone the flutes are off at most, in each phase. */
    private static final double[] OUT_OF_TUNE = {0, 12, 45, 90, 160};
    private static final double FLUTES = 0.62;
    /** In the end they play this, one note on each beat, and it is right. Whoever has called it has made a song of their own. */
    private static final List<Integer> SONG = List.of(4, 2, 1, 5, 3);
    private static final int SONG_STARTS = 3;

    private final Random random = new Random();
    /** How many beats what is outside has been heard. */
    private int outside;
    /** How many ticks it is until the flute plays, and what. */
    private int flute = -1;
    private float volume;
    private double note;

    void tick(Frame frame, boolean beatStarts) {
        if (flute >= 0 && flute-- == 0) {
            play(frame, BossSounds.FLUTE, volume, note);
        }
        if (!beatStarts) {
            return;
        }
        Plan plan = frame.plan();
        Move move = plan.move();
        int beat = (int) frame.beat();
        int phase = frame.boss().phase();
        if (move != Move.NULLIFY && outside++ % RiteVoice.VOID_BEATS == 0) {
            RiteVoice.playEverywhere(frame.boss().level(), frame.boss().position(), BossSounds.VOID, 1);
        }
        switch (move) {
            // One beat for each part of its name. Those that are gone are hollow.
            case COUNT_IN -> play(frame, beat < phase - 1 ? BossSounds.HOLLOW : BossSounds.DRUM, 1, 1);
            case SHIFT -> {
                if (beat > 0) {
                    play(frame, beat < phase ? BossSounds.HOLLOW : BossSounds.DRUM, 1, 1);
                }
            }
            // It hears the song for the first time, two notes on each beat.
            case RISE -> {
                play(frame, BossSounds.DRUM, 1, 1);
                sing(frame, beat * 2);
                if (beat * 2 + 1 < SONG.size()) {
                    flute = plan.beatTicks() / 2;
                    volume = 1;
                    note = NOTES[song().get(beat * 2 + 1)];
                }
            }
            case SCATTER -> {
                if (beat < SONG_STARTS) {
                    play(frame, BossSounds.DRUM, 0.6, 1);
                }
                sing(frame, beat - SONG_STARTS);
            }
            // It gets quieter and quieter, and when everything is gone nothing is heard.
            case NULLIFY -> {
                if (beat < move.warningBeats()) {
                    play(frame, BossSounds.DRUM, 0.6 - beat * 0.06, 1);
                    play(frame, BossSounds.WARNING, 0.5 - beat * 0.05, 0.7 + beat * 0.1);
                }
            }
            default -> {
                play(frame, move, beat);
                whistle(plan, phase);
            }
        }
    }

    private static List<Integer> song() {
        List<Integer> own = RiteClient.song();
        return own.size() == SONG.size() ? own : SONG;
    }

    private void sing(Frame frame, int index) {
        if (index >= 0 && index < SONG.size()) {
            play(frame, BossSounds.FLUTE, 1, NOTES[song().get(index)]);
        }
    }

    private void play(Frame frame, Move move, int beat) {
        boolean strikes = beat >= move.warningBeats() && beat < move.warningBeats() + move.strikeBeats();
        play(frame, BossSounds.DRUM, strikes ? 1 : 0.6, strikes ? 0.8 : 1);
        if (beat < move.warningBeats()) {
            play(frame, BossSounds.WARNING, 0.6, 0.7 + beat * 0.2);
        }
        if (strikes) {
            double power = BossEffects.power(move);
            play(frame, BossSounds.STRIKE, 0.5 + 0.5 * power, 1.2 - 0.5 * power);
        }
    }

    /** Somewhere between two beats. The note is often that of the body it has grown. */
    private void whistle(Plan plan, int phase) {
        if (random.nextDouble() < FLUTES) {
            int drift = plan.setting().drift().ordinal();
            boolean own = drift > 0 && random.nextDouble() < 0.45;
            flute = plan.beatTicks() / (random.nextBoolean() ? 2 : 4);
            volume = own ? 0.5F : 0.3F;
            note = NOTES[own ? drift : 1 + random.nextInt(NOTES.length - 1)] * Math.pow(2, (random.nextDouble() * 2 - 1) * OUT_OF_TUNE[phase] / 1200);
        }
    }

    private void play(Frame frame, Supplier<SoundEvent> sound, double volume, double pitch) {
        Vec3 at = frame.boss().position();
        frame.boss().level().playLocalSound(at.x(), at.y() + 2, at.z(), sound.get(), SoundSource.HOSTILE, (float) volume * BossSounds.LOUD, (float) pitch, false);
    }
}
