package com.tonywww.dustandash.content.boss.rules;

import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

/**
 * How the boss learns. It watches how everyone fights and, every few moves, leans to what answers it and changes how
 * long a beat is. It never looks at health, damage or equipment.
 */
public final class BossAdaptation {
    /** How long a beat is, in ticks. */
    private static final int[] BEAT_TICKS = {15, 12, 10, 9};
    private static final double[] RANGE_FACTORS = {1, 1.5, 2};
    /** How far it goes between two moves. */
    private static final double[] CHASE_BLOCKS = {3, 4.5, 6};

    /** What a player runs in a tick. */
    private static final double SPRINT = 5.612 / 20;
    /** Farther in one tick is a teleport and not a run. */
    private static final double FARTHEST_STEP = 0.6;
    /** This far from its foot a fighter counts as far away. */
    private static final double FAR = 9;
    /** Someone presses it as long as each blow follows the last within a second, whatever they strike with. */
    private static final int PRESSING_TICKS = 20;

    /** What it has learned: how fast it is, from 0, the slowest, to 3, and where its disorder leans to. */
    public record Setting(int tempo, Drift drift) {
        public static final Setting DEFAULT = new Setting(1, Drift.WANDER);

        public Setting {
            if (tempo < 0 || tempo >= BEAT_TICKS.length) throw new IllegalArgumentException("No such tempo: " + tempo);
        }

        /** The step of its beat, 0 to 3: some bodies are slower. */
        int beat() {
            return Math.max(0, tempo + drift.tempo);
        }

        public int beatTicks() {
            return BEAT_TICKS[beat()];
        }

        int range() {
            return drift.range;
        }

        public double rangeFactor() {
            return RANGE_FACTORS[drift.range];
        }

        public double chaseBlocks() {
            return CHASE_BLOCKS[drift.chase];
        }
    }

    /**
     * When it changes, and which of the two it may change. Rates are parts of 1.
     *
     * @param moves      it draws its conclusions after this many moves; who met fewer does not count
     * @param manyHits   struck this often or more: slower
     * @param fewHits    struck this often or less, and out of the way by {@code earlyBeats} or more: faster
     * @param far        up and out for who is far away for this part of the time
     * @param shots      up and out for who lands this part of their blows from far away
     * @param pressing   spikes for who strikes it blow upon blow from nearby for this part of the time
     * @param fast       over the ground for who moves at this part of a sprint, all in all
     * @param struck     a heavy lump for who is struck by this part of the moves
     * @param up         a flame for who stays in the air for this part of the time
     */
    public record Rules(boolean tempo, boolean drift, int moves, double manyHits, double fewHits, double earlyBeats,
                        double far, double shots, double pressing, double fast, double struck, double up) {
        public static final Rules DEFAULT = new Rules(true, true, 4, 0.4, 0.15, 1, 0.2, 0.4, 0.5, 0.28, 0.5, 0.35);
    }

    /** What it saw of the fighter in the middle, and what came of it. */
    public record Lesson(Setting before, Setting after, double hits, double earlyBeats, double speed, double far, double pressing, double shots,
                         double up) {
    }

    private static final class Measure {
        private int moves;
        private int hits;
        private double earlyBeats;
        private int dodges;
        private double walked;
        private int ticks;
        private int upTicks;
        private int farTicks;
        private int freeTicks;
        private int sinceBlow = PRESSING_TICKS;
        private int pressingTicks;
        private int blows;
        private int shots;

        private static double part(double count, int all) {
            return all == 0 ? 0 : count / all;
        }
    }

    private final Rules rules;
    private final Map<UUID, Measure> measures = new LinkedHashMap<>();
    private Setting setting;

    public BossAdaptation(Rules rules, Setting first) {
        this.rules = rules;
        this.setting = first;
    }

    public Setting setting() {
        return setting;
    }

    private Measure of(UUID fighter) {
        return measures.computeIfAbsent(fighter, id -> new Measure());
    }

    /** A move came down on a fighter or next to them. */
    public void met(UUID fighter) {
        of(fighter).moves++;
    }

    /** The move did strike them. */
    public void struck(UUID fighter) {
        of(fighter).hits++;
    }

    /** A fighter left the ground a move warned of, this many beats before it came down. */
    public void leftEarly(UUID fighter, double beats) {
        Measure measure = of(fighter);
        measure.earlyBeats += beats;
        measure.dodges++;
    }

    /**
     * One tick of a fighter.
     *
     * @param walked how far they moved
     * @param away   how far they are from its foot
     * @param up     whether they stay in the air
     * @param free   whether nothing threatens them; only then the distance is their own choice
     */
    public void watched(UUID fighter, double walked, double away, boolean up, boolean free) {
        Measure measure = of(fighter);
        measure.ticks++;
        measure.walked += Math.min(FARTHEST_STEP, walked);
        if (measure.sinceBlow++ < PRESSING_TICKS) measure.pressingTicks++;
        if (up) measure.upTicks++;
        if (!free) return;
        measure.freeTicks++;
        if (away > FAR) measure.farTicks++;
    }

    /** A fighter struck it from this far away, with whatever. */
    public void blow(UUID fighter, double blocks) {
        Measure measure = of(fighter);
        measure.blows++;
        if (blocks > FAR) measure.shots++;
        else measure.sinceBlow = 0;
    }

    /** Whether someone has met enough moves for a conclusion. */
    boolean hasSeenEnough() {
        return measures.values().stream().anyMatch(measure -> measure.moves >= rules.moves());
    }

    /** Draws its conclusions and starts to measure anew. In its last phase it does not lean elsewhere any more. */
    public Lesson learn(boolean mayDrift) {
        List<Measure> counted = measures.values().stream().filter(measure -> measure.moves >= rules.moves()).toList();
        measures.clear();
        if (counted.isEmpty()) return new Lesson(setting, setting, 0, 0, 0, 0, 0, 0, 0);
        double hits = middle(counted, measure -> Measure.part(measure.hits, measure.moves));
        double early = middle(counted, measure -> Measure.part(measure.earlyBeats, measure.dodges));
        double speed = middle(counted, measure -> Measure.part(measure.walked, measure.ticks) / SPRINT);
        double far = middle(counted, measure -> Measure.part(measure.farTicks, measure.freeTicks));
        double pressing = middle(counted, measure -> Measure.part(measure.pressingTicks, measure.ticks));
        double shots = middle(counted, measure -> Measure.part(measure.shots, measure.blows));
        double up = middle(counted, measure -> Measure.part(measure.upTicks, measure.ticks));
        int tempo = setting.tempo();
        if (rules.tempo()) {
            if (hits >= rules.manyHits()) tempo = Math.max(0, tempo - 1);
            else if (hits <= rules.fewHits() && early >= rules.earlyBeats()) tempo = Math.min(BEAT_TICKS.length - 1, tempo + 1);
        }
        Drift drift = setting.drift();
        if (rules.drift() && mayDrift) {
            double farther = Math.max(far / rules.far(), shots / rules.shots());
            double nearer = pressing / rules.pressing();
            double faster = speed / rules.fast();
            // Up there everybody is fast and far away, and struck by more than one body.
            if (up >= rules.up()) drift = Drift.RISE;
            // Whoever is struck all the time is so wherever they stand. Of the rest it answers what stands out most, if anything does.
            else if (hits >= rules.struck()) drift = Drift.CLUMP;
            else if (Math.max(farther, Math.max(nearer, faster)) >= 1) {
                drift = farther >= nearer && farther >= faster ? Drift.REACH : nearer > faster ? Drift.BRISTLE : Drift.SPRAWL;
            }
        }
        Setting before = setting;
        setting = new Setting(tempo, drift);
        return new Lesson(before, setting, hits, early, speed, far, pressing, shots, up);
    }

    /** The fighter in the middle, so that one very good or very bad one does not decide for all. */
    private static double middle(List<Measure> measures, ToDoubleFunction<Measure> value) {
        double[] sorted = measures.stream().mapToDouble(value).sorted().toArray();
        return (sorted[(sorted.length - 1) / 2] + sorted[sorted.length / 2]) / 2;
    }
}
