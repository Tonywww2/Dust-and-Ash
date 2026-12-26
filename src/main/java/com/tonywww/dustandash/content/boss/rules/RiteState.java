package com.tonywww.dustandash.content.boss.rules;

import com.tonywww.dustandash.content.boss.rules.BossBody.Drift;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * How far a ritual is, and what may be done next. The ground is cleared first and the name is written last; everything between may
 * be done in any order, and all but the name may not be needed at all. Nothing here knows the game. Places count from the middle of the
 * altar, on the ground; times are in ticks since the ritual began. All of it is a list of numbers, which is how it is saved and sent.
 */
public final class RiteState {
    /** So long after the beginning the two blocks of the altar start to become one, and then they are. */
    public static final int JOINS = 3;
    public static final int JOINED = JOINS + 44;
    /** The time counts in beats once the name is written. */
    public static final int BEAT = 12;
    /** The white line around the ground consists of so many parts. Whoever walks along it clears the ground next to each. */
    public static final int SECTORS = 36;
    /** The line is walked if one is no farther away from it. */
    private static final double BESIDE_THE_LINE = 3.2;
    /** Up to so far from the altar and so high everything is lifted. */
    public static final double CLEARED = 16.5;
    public static final int CEILING = 24;
    /** The dust source is at most so high above the altar. */
    public static final int SOURCE_REACH = 3;
    /** The white frame: so many blocks to each side of its middle, and so many upwards. */
    public static final int FRAME_REACH = 2;
    public static final int FRAME_HEIGHT = 5;
    /** The white circles for the gems, of which only the first may be needed, and those for the crystals at both sides of the altar. */
    public static final List<Spot> CIRCLES = List.of(new Spot(0, 8), new Spot(7, 2), new Spot(4, -6), new Spot(-4, -6), new Spot(-7, 2));
    public static final List<Spot> SIDES = List.of(new Spot(-2, 0), new Spot(2, 0));
    /** What lies in a circle at a side of the altar. */
    public static final int LIGHT = 1;
    public static final int DARK = 2;
    /** The parts of its name. */
    public static final int SIGNS = 4;
    /** So long after both lie there light and dark start to slide towards each other, and so long it takes. */
    private static final int WAITS = 8;
    public static final int MERGES = 26;

    /** The beats after the name was written: what was built is taken, its name is said, the ring closes, and it comes. */
    public static final int TAKEN_BEATS = 4;
    public static final int RING_FORMS = 8;
    public static final int RING_CLOSES = 12;
    public static final int COMES = 13;

    /** There are at most so many steps for which there is nothing on the ground. */
    public static final int MOST_OTHERS = 8;

    /**
     * What has to be done before the name can be written.
     *
     * @param work   from how many blocks on something counts as built; 0 if nobody has to build anything
     * @param others for each step for which there is nothing on the ground, how much of it there is to do
     */
    public record Needs(boolean clear, int work, int gems, boolean crystals, boolean blood, List<Integer> others) {
        /** Those of the mod itself. */
        public static final Needs USUAL = new Needs(true, 8, 5, true, true, List.of());
    }

    /** What the ritual is about. */
    public enum Stage {
        /** The steps before the name. */
        PREPARING,
        /** The name is written, and nothing can be done any more. */
        NAMED,
        FIGHTING,
        /** Everything goes back to where it was. */
        RETURNING
    }

    // Where each number is
    private static final int AGE = 0;
    private static final int STAGE = 1;
    private static final int SINCE = 2;
    private static final int SOURCE = 3;
    private static final int WORK = 4;
    private static final int BLED = 5;
    private static final int BLED_AT = 6;
    private static final int BLED_FROM = 7;
    private static final int WON = 10;
    private static final int SECTOR = 11;
    private static final int GEM = SECTOR + SECTORS;
    private static final int GEM_AT = GEM + 5;
    private static final int CRYSTAL = GEM_AT + 5;
    private static final int CRYSTAL_AT = CRYSTAL + 2;
    private static final int SIGN = CRYSTAL_AT + 2;
    private static final int SIGN_AT = SIGN + SIGNS;
    /** From here on it says what is needed. Rituals that are older than that need the usual. */
    private static final int NEEDS = SIGN_AT + SIGNS;
    private static final int LEAST_WORK = NEEDS + 1;
    private static final int GEMS = NEEDS + 2;
    private static final int PAIR = NEEDS + 3;
    private static final int BLOOD = NEEDS + 4;
    private static final int OTHERS = NEEDS + 5;
    private static final int LEFT = NEEDS + 6;
    private static final int NUMBERS = LEFT + MOST_OTHERS;

    private final int[] numbers;

    /** @param source how far above the altar the dust source is */
    public RiteState(int source, Needs needs) {
        this.numbers = new int[NUMBERS];
        numbers[SOURCE] = source;
        need(needs);
        if (needs.work() == 0) {
            numbers[WORK] = -1;
        }
        if (!needs.clear()) {
            Arrays.fill(numbers, SECTOR, SECTOR + SECTORS, JOINED);
        }
    }

    /** @param numbers those of {@link #numbers}; fails if they cannot be */
    public RiteState(int[] numbers) {
        if (numbers.length != NEEDS && numbers.length != NUMBERS || numbers[STAGE] < 0 || numbers[STAGE] >= Stage.values().length) {
            throw new IllegalArgumentException("Not the state of a ritual: " + Arrays.toString(numbers));
        }
        this.numbers = Arrays.copyOf(numbers, NUMBERS);
        if (numbers.length == NEEDS) {
            need(Needs.USUAL);
        }
    }

    private void need(Needs needs) {
        numbers[NEEDS] = needs.clear() ? 1 : 0;
        numbers[LEAST_WORK] = needs.work();
        numbers[GEMS] = needs.gems();
        numbers[PAIR] = needs.crystals() ? 1 : 0;
        numbers[BLOOD] = needs.blood() ? 1 : 0;
        numbers[OTHERS] = needs.others().size();
        for (int i = 0; i < needs.others().size(); i++) numbers[LEFT + i] = needs.others().get(i);
    }

    public int[] numbers() {
        return numbers.clone();
    }

    public void tick() {
        numbers[AGE]++;
    }

    /** Shows the state of {@code before} one moment later. If only a tick or two are missing or too many, its clock goes on. */
    public void follow(RiteState before) {
        if (before.stage() == stage() && Math.abs(before.age() - age()) <= 2) {
            numbers[AGE] = before.age();
        }
    }

    public int age() {
        return numbers[AGE];
    }

    public Stage stage() {
        return Stage.values()[numbers[STAGE]];
    }

    public void enter(Stage stage) {
        numbers[STAGE] = stage.ordinal();
        numbers[SINCE] = numbers[AGE];
    }

    /** How many ticks ago the present stage began. */
    public int stageAge() {
        return numbers[AGE] - numbers[SINCE];
    }

    /** How far above the altar the dust source is. */
    public int source() {
        return numbers[SOURCE];
    }

    // Clearing the ground

    /** Which part of the circle a place belongs to. */
    public static int sector(double x, double z) {
        double turn = Math.atan2(x, z) / (Math.PI * 2);
        return Math.floorMod((int) Math.floor((turn < 0 ? turn + 1 : turn) * SECTORS), SECTORS);
    }

    /** Whether someone who is there walks along the line. */
    public static boolean isAtTheLine(double x, double y, double z) {
        return Math.abs(Math.hypot(x, z) - BossMoves.ARENA) <= BESIDE_THE_LINE && Math.abs(y) <= CEILING;
    }

    /** When the ground of a part of the line was cleared; 0 if it was not. */
    public int clearedAt(int sector) {
        return numbers[SECTOR + sector];
    }

    /** @return whether that part of the ground is to be cleared now */
    public boolean clear(int sector) {
        if (stage() != Stage.PREPARING || clearedAt(sector) > 0) return false;
        numbers[SECTOR + sector] = Math.max(1, age());
        return true;
    }

    public boolean isCleared() {
        return IntStream.range(0, SECTORS).allMatch(sector -> clearedAt(sector) > 0 && clearedAt(sector) <= age());
    }

    /** Whether anything but the ground and the name may be done. */
    public boolean isOpen() {
        return stage() == Stage.PREPARING && isCleared();
    }

    // What someone builds

    /** Whether a block is within the white frame. */
    public static boolean isInFrame(int x, int y, int z) {
        return Math.abs(x - BossMoves.REFUGE.x()) <= FRAME_REACH && Math.abs(z - BossMoves.REFUGE.z()) <= FRAME_REACH && y >= 0 && y < FRAME_HEIGHT;
    }

    /** How many blocks there are in the frame; below 0 if nobody has to build anything. */
    public int work() {
        return numbers[WORK];
    }

    public void work(int blocks) {
        numbers[WORK] = blocks;
    }

    public boolean hasFrame() {
        return work() >= 0;
    }

    public boolean isBuilt() {
        return !hasFrame() || work() >= numbers[LEAST_WORK];
    }

    // Gems and crystals

    /** The circles into which a gem has to be put. */
    public List<Spot> circles() {
        return CIRCLES.subList(0, numbers[GEMS]);
    }

    /** The places of the crystals, if any are needed. */
    public List<Spot> sides() {
        return numbers[PAIR] == 0 ? List.of() : SIDES;
    }

    /** The element of the gem in a circle, by the order of {@link Drift}; 0 if there is none. */
    public int gem(int circle) {
        return numbers[GEM + circle];
    }

    public int gemAt(int circle) {
        return numbers[GEM_AT + circle];
    }

    public boolean putGem(int circle, int element) {
        if (!isOpen() || circle >= numbers[GEMS] || gem(circle) != 0 || circleOf(element) >= 0) return false;
        numbers[GEM + circle] = element;
        numbers[GEM_AT + circle] = age();
        return true;
    }

    /** Where the gem of an element lies, or -1. */
    public int circleOf(int element) {
        return IntStream.range(0, CIRCLES.size()).filter(circle -> gem(circle) == element).findFirst().orElse(-1);
    }

    /** The elements in the order in which their gems were put down. That is the order of the notes, too. */
    public List<Integer> song() {
        return IntStream.range(0, CIRCLES.size()).filter(circle -> gem(circle) != 0).boxed().sorted(Comparator.comparingInt(this::gemAt)).map(this::gem).toList();
    }

    /** When the last gem was put down; 0 as long as one is missing. */
    public int gemsLaidAt() {
        return isSung() ? IntStream.range(0, CIRCLES.size()).map(this::gemAt).max().orElseThrow() : 0;
    }

    public boolean isSung() {
        return song().size() >= numbers[GEMS];
    }

    /** {@link #LIGHT} or {@link #DARK} at a side of the altar; 0 if nothing is there. */
    public int crystal(int side) {
        return numbers[CRYSTAL + side];
    }

    public int crystalAt(int side) {
        return numbers[CRYSTAL_AT + side];
    }

    public boolean putCrystal(int side, int which) {
        if (!isOpen() || sides().isEmpty() || crystal(side) != 0 || crystal(1 - side) == which) return false;
        numbers[CRYSTAL + side] = which;
        numbers[CRYSTAL_AT + side] = age();
        return true;
    }

    /** When light and dark start to become one; 0 as long as one is missing. */
    public int mergesFrom() {
        return crystal(0) == 0 || crystal(1) == 0 ? 0 : Math.max(crystalAt(0), crystalAt(1)) + WAITS;
    }

    public boolean isPaired() {
        return sides().isEmpty() || mergesFrom() > 0;
    }

    /** Whether there is neither light nor shadow any more. */
    public boolean isShadowless() {
        return mergesFrom() > 0 && age() >= mergesFrom() + MERGES;
    }

    // The other steps

    /** How many there are. */
    public int others() {
        return numbers[OTHERS];
    }

    /** How much there is left to do for one of them; 0 if it is done. */
    public int left(int other) {
        return numbers[LEFT + other];
    }

    public void leave(int other, int left) {
        numbers[LEFT + other] = left;
    }

    /** The same for all of them together. */
    public int left() {
        return IntStream.range(0, others()).map(this::left).sum();
    }

    // Blood and the name

    /** Someone cuts themselves at a place. */
    public boolean bleed(double x, double y, double z) {
        if (!isOpen() || !needsBlood()) return false;
        numbers[BLED]++;
        numbers[BLED_AT] = age();
        double[] from = {x, y, z};
        for (int axis = 0; axis < 3; axis++) numbers[BLED_FROM + axis] = (int) Math.round(from[axis] * 16);
        return true;
    }

    /** If not, whoever is there when the name is written fights. */
    public boolean needsBlood() {
        return numbers[BLOOD] == 1;
    }

    /** How many have given their blood. */
    public int bled() {
        return numbers[BLED];
    }

    public int bledAt() {
        return numbers[BLED_AT];
    }

    /** Where the last one was, on one axis. */
    public double bledFrom(int axis) {
        return numbers[BLED_FROM + axis] / 16.0;
    }

    /** Whether only the name is missing. */
    public boolean mayBeNamed() {
        return isOpen() && steps().allMatch(done -> done);
    }

    /** For each step before the name that is needed, whether it is done. */
    private Stream<Boolean> steps() {
        Stream<Boolean> fixed = Stream.of(numbers[NEEDS] == 0 ? null : isCleared(), hasFrame() ? isCleared() && isBuilt() : null, circles().isEmpty() ? null : isSung(),
            sides().isEmpty() ? null : isPaired(), needsBlood() ? bled() > 0 : null);
        return Stream.concat(fixed.filter(Objects::nonNull), IntStream.range(0, others()).mapToObj(other -> left(other) == 0));
    }

    /** How much of what comes before the name is done, from 0 to 1. */
    public double progress() {
        List<Boolean> steps = steps().toList();
        return steps.isEmpty() ? 1 : (double) steps.stream().filter(done -> done).count() / steps.size();
    }

    /** Which sign is on a side of the altar, from 1 to {@link #SIGNS}; 0 if there is none. */
    public int sign(int side) {
        return numbers[SIGN + side];
    }

    public int signAt(int side) {
        return numbers[SIGN_AT + side];
    }

    public int signs() {
        return (int) IntStream.range(0, SIGNS).filter(side -> sign(side) != 0).count();
    }

    /** @return the sign that is on the side now, from 1 on; 0 if none can be carved there */
    public int carve(int side) {
        if (!mayBeNamed() || sign(side) != 0) return 0;
        numbers[SIGN + side] = signs() + 1;
        numbers[SIGN_AT + side] = age();
        return sign(side);
    }

    /** It is defeated. */
    public void win() {
        enter(Stage.RETURNING);
        numbers[WON] = 1;
    }

    public boolean isWon() {
        return numbers[WON] == 1;
    }

    /** Nobody was left to fight it. Only blood and name have to be given again. */
    public void fail() {
        enter(Stage.PREPARING);
        Arrays.fill(numbers, BLED, WON, 0);
        Arrays.fill(numbers, SIGN, NEEDS, 0);
    }

    // The ring that closes, and the way back

    /** How far from the middle the ring is at a beat after {@link #RING_CLOSES}. It has closed when the boss comes. */
    public static double ring(double beat) {
        return (BossMoves.ARENA + 0.5) * (COMES - beat) / (COMES - RING_CLOSES);
    }

    /** Whether it sweeps someone away at that moment. It has to be jumped over. */
    public static boolean isSwept(double beat, double x, double y, double z) {
        return beat >= RING_CLOSES && y < 0.6 && Math.abs(Math.hypot(x, z) - ring(beat)) < 0.75;
    }

    /** How many ticks after the start of {@link Stage#RETURNING} a block is back. The lower ones come first: some of them would fall. */
    public static int back(int x, int y, int z) {
        return FLIES + (int) ((y + 1) * 2.5 + BossForms.scatter(x, z, 0) * 2.4);
    }

    /** How long it is on its way. */
    public static final int FLIES = 24;
    /** After that everything is back. */
    public static final int ALL_BACK = FLIES + (int) ((CEILING + 2) * 2.5);
}
