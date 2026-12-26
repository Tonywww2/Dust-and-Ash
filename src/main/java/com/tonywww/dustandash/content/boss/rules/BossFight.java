package com.tonywww.dustandash.content.boss.rules;

import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Lesson;
import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Setting;
import com.tonywww.dustandash.content.boss.rules.BossBody.Shape;
import com.tonywww.dustandash.content.boss.rules.BossForms.Cell;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Beat;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Contact;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Footprint;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Pose;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Start;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A fight from the first beat to the last block: which move comes next, whom it strikes and when the body changes. Health is
 * kept elsewhere; whoever keeps it calls {@link #phaseCleared()}.
 */
public final class BossFight {
    public static final int LAST_PHASE = 4;

    private static final Map<Integer, List<Move>> MOVES = Map.of(
        1, List.of(Move.ROLL, Move.LOOP, Move.SWEEP, Move.SPIKE),
        2, List.of(Move.CUT, Move.SLAM, Move.FLIP),
        3, List.of(Move.PRESS, Move.SINK, Move.ECHO, Move.ARC),
        4, List.of(Move.EVERT, Move.PASS, Move.UNFOLD, Move.WRAP));

    /** It remembers where everyone was for five seconds. */
    private static final int TRAIL_SPOTS = 50;
    /** Whoever has not been on the ground for this long stays in the air; a jump is shorter. */
    private static final int UP_TICKS = 20;
    /** After so many moves for someone in the air there is one for someone on the ground, if anybody is there. */
    private static final int MOST_MOVES_UP = 2;
    private static final int DEEP_GROUND_BEATS = 22;
    /** The deep ground comes and goes within this many ticks. */
    private static final int DEEP_GROUND_FADES = 12;

    /**
     * Someone in the arena, where they stand now. The middle of the arena is at 0, the ground at {@code y} 0. Whoever {@code rides}
     * stands on its body. It does not rise to them as to someone in the air: it would take them along and never stop.
     */
    public record Fighter(UUID id, double x, double y, double z, boolean rides) {
        public Fighter(UUID id, double x, double y, double z) {
            this(id, x, y, z, false);
        }
    }

    /**
     * What a move does to whom it strikes: a fixed amount and a share of the boss's attack damage, before armour. Written as
     * {@code 5+35%}, which is also how it is configured.
     */
    public record Damage(double fixed, double percent) {
        public static final Damage DEFAULT = new Damage(0, 100);
        private static final Pattern TEXT = Pattern.compile("\\s*(\\d+(?:\\.\\d+)?)\\s*\\+\\s*(\\d+(?:\\.\\d+)?)\\s*%\\s*");

        public Damage {
            if (!(fixed >= 0 && percent >= 0 && fixed + percent < Double.POSITIVE_INFINITY)) {
                throw new IllegalArgumentException("Damage cannot be " + fixed + "+" + percent + "%");
            }
        }

        /** Reads {@code 5+35%}. */
        public static Damage parse(String text) {
            Matcher matcher = TEXT.matcher(text);
            if (!matcher.matches()) throw new IllegalArgumentException("Expected damage like 5+35%, not \"" + text + "\"");
            return new Damage(Double.parseDouble(matcher.group(1)), Double.parseDouble(matcher.group(2)));
        }

        public double amount(double attackDamage) {
            return fixed + attackDamage * percent / 100;
        }

        @Override
        public String toString() {
            return plain(fixed) + "+" + plain(percent) + "%";
        }

        private static String plain(double number) {
            return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
        }
    }

    /** What the game has to show, play and do. */
    public interface Listener {
        void moveStarted(Plan plan);

        void beat(Plan plan, int beat);

        /** With a beat it has aimed once more at how high its opponent is, see {@link Plan#aim}. */
        default void aimed(Plan plan, int beat) {
        }

        /** A move strikes a fighter, at most once each. It comes from {@code source}. */
        void hit(UUID fighter, Plan plan, Spot source, Damage damage);

        void phaseStarted(int phase);

        /** It has drawn its conclusions; whatever changes, changes with the next move. */
        void learned(Lesson lesson);
    }

    /** What a fighter does during the present move. */
    private static final class Answer {
        private boolean struck;
        private int lastShadedTick = -1;
    }

    /** Ground that takes longer to cross, from one tick to another. */
    public record DeepGround(Spot middle, int from, int to) {
        /** What is deep once a move has started at {@code tick}; null if nothing is. */
        public static DeepGround after(DeepGround before, Plan plan, int tick) {
            if (plan.move() == Move.BEND) return new DeepGround(BossMoves.deepGround(plan), tick, tick + DEEP_GROUND_BEATS * plan.beatTicks());
            // It sinks into the deep ground and takes it along: nobody could run from a mound in it.
            if (plan.move() == Move.SINK && before != null) return new DeepGround(before.middle, before.from, Math.min(before.to, tick + DEEP_GROUND_FADES));
            return before;
        }

        /** How deep it is, from 0 to 1. */
        public double strength(double tick) {
            return BossForms.clamp(Math.min(tick - from, to - tick) / DEEP_GROUND_FADES, 0, 1);
        }
    }

    private final Random random;
    private final BossAdaptation adaptation;
    private final Map<Move, Damage> damages;
    private final List<Cell> work;
    private final Listener listener;
    private final Deque<Move> next = new ArrayDeque<>(List.of(Move.COUNT_IN));
    private final Map<UUID, Deque<Footprint>> trails = new HashMap<>();
    /** For how many ticks everyone has been in the air. */
    private final Map<UUID, Integer> up = new HashMap<>();
    private final Map<UUID, Answer> answers = new HashMap<>();
    private Map<UUID, Fighter> before = Map.of();
    private Move lastDealt;
    private int phase;
    private boolean cleared;
    private boolean ending;
    private int tick;
    private Pose pose;
    private double height;
    private Shape shape;
    private Plan plan;
    private int moveTick;
    private DeepGround deepGround;
    /** Whom it goes for with the present move. */
    private UUID aimed;
    private int movesUp;

    /**
     * It counts in and goes on from the start of {@code phase}. A move without an entry in {@code damages} does
     * {@link Damage#DEFAULT}. For {@code work} see {@link Start}.
     */
    public BossFight(int phase, long seed, Pose start, BossAdaptation adaptation, Map<Move, Damage> damages, List<Cell> work, Listener listener) {
        if (phase < 1 || phase > LAST_PHASE) throw new IllegalArgumentException("There is no phase " + phase);
        this.phase = phase;
        this.random = new Random(seed);
        this.pose = start;
        this.adaptation = adaptation;
        this.shape = Shape.random(adaptation.setting().drift(), random);
        this.damages = Map.copyOf(damages);
        this.work = List.copyOf(work);
        this.listener = listener;
    }

    /** Someone has called it: before anything else it grows out of the middle of the arena. */
    public void rise() {
        next.clear();
        next.add(Move.RISE);
    }

    public int phase() {
        return phase;
    }

    /** The present move; null before the first tick. */
    public Plan plan() {
        return plan;
    }

    /** Whether another move starts with the next tick. */
    public boolean isMoveOver() {
        return plan == null || moveTick >= plan.ticks();
    }

    /** How far the present move is, in ticks. */
    public int moveTick() {
        return moveTick;
    }

    /** How far the present move is, in beats. */
    public double beat() {
        return plan == null ? 0 : (double) moveTick / plan.beatTicks();
    }

    /** Whether hitting it does anything now. */
    public boolean isVulnerable() {
        return plan != null && !ending && plan.move() != Move.NULLIFY && plan.move() != Move.SHIFT && plan.move() != Move.RISE;
    }

    /** The body has come apart and nothing follows. */
    public boolean isOver() {
        return ending && plan.move() == Move.SCATTER && moveTick >= plan.ticks();
    }

    /** A fighter has struck it. */
    public void struckBy(UUID fighter) {
        Fighter known = before.get(fighter);
        if (known != null && plan != null) adaptation.blow(fighter, away(known));
    }

    /** How far someone is away from its foot, or from where its body ends above them or below. */
    private double away(Fighter fighter) {
        double floor = plan.floor(beat());
        double beyond = Math.max(0, Math.max(floor - fighter.y(), fighter.y() - floor - BossBody.of(plan.shape()).height));
        return Math.hypot(plan.foot(beat()).distance(fighter.x(), fighter.z()), beyond);
    }

    /** How high the floor of a move against this fighter has to be. */
    private double goal(Fighter fighter) {
        return up.getOrDefault(fighter.id(), 0) >= UP_TICKS ? fighter.y() : 0;
    }

    /** All of its health in this phase is gone. It finishes the move, then changes; after the last phase it ends. */
    public void phaseCleared() {
        cleared = true;
    }

    /** One tick. {@code target} is the one it goes for with its next move, unless it has to come down to someone on the ground. */
    public void tick(Collection<Fighter> fighters, Fighter target) {
        if (isOver()) return;
        tick++;
        for (Fighter fighter : fighters) up.put(fighter.id(), fighter.rides() || fighter.y() < BossMoves.AIR ? 0 : up.getOrDefault(fighter.id(), 0) + 1);
        if (isMoveOver()) start(fighters, target);
        int beatTicks = plan.beatTicks();
        if (tick % BossMoves.TICKS_PER_STEP == 0) fighters.forEach(this::remember);
        if (moveTick % beatTicks == 0) {
            int beat = moveTick / beatTicks;
            Fighter aim = fighters.stream().filter(fighter -> fighter.id().equals(aimed)).findFirst().orElse(target);
            if (beat >= 1 && beat <= plan.lastAim() && plan.goal() != goal(aim)) {
                plan.aim(beat, goal(aim));
                listener.aimed(plan, beat);
            }
            if (plan.move() == Move.SINK && beat < plan.move().strikeBeats()) {
                Fighter last = before.getOrDefault(aim.id(), aim);
                plan.raiseAround(beat, aim.x(), goal(aim), aim.z(), aim.x() - last.x(), aim.z() - last.z());
            }
            listener.beat(plan, beat);
        }
        Contact contact = new Contact(plan, moveTick);
        for (Fighter fighter : fighters) {
            Answer answer = answers.computeIfAbsent(fighter.id(), id -> new Answer());
            measure(fighter, answer);
            if (!answer.struck && contact.strikes(fighter.x(), fighter.y(), fighter.z())) strike(fighter, answer);
        }
        Map<UUID, Fighter> now = new HashMap<>();
        fighters.forEach(fighter -> now.put(fighter.id(), fighter));
        before = now;
        trails.keySet().retainAll(now.keySet());
        up.keySet().retainAll(now.keySet());
        moveTick++;
        if (moveTick < plan.ticks()) return;
        pose = plan.after();
        height = plan.floor(plan.move().beats());
    }

    /** By how much crossing the ground is slowed at a place, see {@link BossMoves#stride}. */
    public double strideAt(double x, double z) {
        return deepGround == null ? 1 : BossMoves.stride(deepGround.middle(), deepGround.strength(tick), x, z);
    }

    private void remember(Fighter fighter) {
        Deque<Footprint> trail = trails.computeIfAbsent(fighter.id(), id -> new ArrayDeque<>());
        trail.add(new Footprint(fighter.x(), fighter.y() < BossMoves.AIR ? 0 : fighter.y(), fighter.z()));
        if (trail.size() > TRAIL_SPOTS) trail.remove();
    }

    /** The first, unless too many moves went up already. */
    private Fighter aim(Collection<Fighter> fighters, Fighter target) {
        if (movesUp < MOST_MOVES_UP || goal(target) == 0) return target;
        return fighters.stream().filter(fighter -> goal(fighter) == 0)
            .min(Comparator.comparingDouble(fighter -> pose.spot().distance(fighter.x(), fighter.z()))).orElse(target);
    }

    private void start(Collection<Fighter> fighters, Fighter first) {
        Fighter target = aim(fighters, first);
        aimed = target.id();
        if (cleared && !ending) endPhase();
        Setting setting = adaptation.setting();
        if (next.peek() == Move.RESHAPE) learn();
        if (next.isEmpty()) deal();
        Move move = next.remove();
        // Until it has changed it still has the body of the phase before.
        int body = move == Move.SHIFT || move == Move.NULLIFY ? phase - 1 : phase;
        List<Footprint> trail = List.copyOf(trails.getOrDefault(target.id(), new ArrayDeque<>()));
        // It grows its new body in the time it has had so far.
        if (move != Move.RESHAPE) setting = adaptation.setting();
        Shape next = switch (move) {
            // A hypercube shows another side of itself each time.
            case STEP -> phase == LAST_PHASE ? Shape.random(shape.drift(), random) : shape.twisted(random);
            case RESHAPE -> Shape.random(adaptation.setting().drift(), random);
            default -> shape;
        };
        double goal = goal(target);
        if (move.isAttack() || move == Move.REST) movesUp = goal > 0 && move != Move.REST ? movesUp + 1 : 0;
        plan = BossMoves.plan(new Start(move, body, setting, shape, next, pose, height, new Spot(target.x(), target.z()), goal, trail,
            move == Move.SCATTER || move == Move.NULLIFY ? work : List.of()), random.nextLong());
        shape = next;
        moveTick = 0;
        answers.clear();
        deepGround = DeepGround.after(deepGround, plan, tick);
        listener.moveStarted(plan);
    }

    /** Reshaping stands in the queue wherever it may learn. It is skipped if there is nothing to change. */
    private void learn() {
        next.remove();
        if (!adaptation.hasSeenEnough()) return;
        Lesson lesson = adaptation.learn(phase != LAST_PHASE);
        listener.learned(lesson);
        if (lesson.after().beatTicks() != lesson.before().beatTicks()) next.push(Move.COUNT_IN);
        if (lesson.after().drift() != lesson.before().drift()) next.push(Move.RESHAPE);
    }

    private void endPhase() {
        cleared = false;
        next.clear();
        if (phase == LAST_PHASE) {
            ending = true;
            next.add(Move.SCATTER);
            return;
        }
        phase++;
        if (phase == LAST_PHASE) next.add(Move.NULLIFY);
        next.add(Move.SHIFT);
        next.add(Move.COUNT_IN);
        next.add(Move.STEP);
        listener.phaseStarted(phase);
    }

    /**
     * Every move of the phase twice, in any order but never twice in a row. After every fourth it learns and rests, so that the
     * new body can be looked at.
     */
    private void deal() {
        List<Move> moves = new ArrayList<>(MOVES.get(phase));
        moves.addAll(MOVES.get(phase));
        do {
            Collections.shuffle(moves, random);
        } while (moves.get(0) == lastDealt || repeats(moves));
        lastDealt = moves.get(moves.size() - 1);
        for (int i = 0; i < moves.size(); i++) {
            if (phase == 3 && i % 4 == 2) next.add(Move.BEND);
            next.add(moves.get(i));
            next.add(Move.STEP);
            if (i % 4 != 3) continue;
            next.add(Move.RESHAPE);
            // In the last phase it is open after unfolding instead.
            if (phase == LAST_PHASE) continue;
            next.add(Move.REST);
            next.add(Move.STEP);
        }
    }

    private static boolean repeats(List<Move> moves) {
        for (int i = 1; i < moves.size(); i++) {
            if (moves.get(i) == moves.get(i - 1)) return true;
        }
        return false;
    }

    private void measure(Fighter fighter, Answer answer) {
        Move move = plan.move();
        UUID id = fighter.id();
        // How far away someone stays shows while nothing threatens them; the moves themselves carry it this way and that.
        boolean free = move == Move.STEP || move == Move.REST || move.isAttack() && move.beat((int) beat()) == Beat.RECOVERY;
        if (move == Move.NULLIFY || !free && !move.isAttack()) return;
        Fighter last = before.getOrDefault(id, fighter);
        adaptation.watched(id, Math.hypot(fighter.x() - last.x(), fighter.z() - last.z()), away(fighter), goal(fighter) > 0, free);
        if (!move.isAttack()) return;
        int strikeTick = move.warningBeats() * plan.beatTicks();
        if (moveTick > strikeTick) return;
        boolean shaded = move.isShadedFromTheStart() && BossMoves.isShaded(plan, fighter.x(), fighter.y(), fighter.z(), BossMoves.REACH);
        if (moveTick < strikeTick) {
            if (shaded) answer.lastShadedTick = moveTick;
            return;
        }
        adaptation.met(id);
        if (answer.lastShadedTick >= 0 && !shaded) adaptation.leftEarly(id, (moveTick - answer.lastShadedTick - 1.0) / plan.beatTicks());
    }

    private void strike(Fighter fighter, Answer answer) {
        answer.struck = true;
        if (plan.move() != Move.NULLIFY) adaptation.struck(fighter.id());
        listener.hit(fighter.id(), plan, plan.source(beat(), fighter.x(), fighter.z()), damages.getOrDefault(plan.move(), Damage.DEFAULT));
    }
}
