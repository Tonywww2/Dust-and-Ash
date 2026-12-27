package com.tonywww.dustandash.content.illumiarm.rules;

/**
 * The light, radiance, bloom and combo of one player, as numbers. It is the player who has them, not the Illumiarm: two of them
 * do not hold twice as much. {@code now} is a clock that counts ticks and never goes back.
 */
public final class LightState {
    /** Radiance never gets higher. */
    public static final double MOST_RADIANCE = 100;
    private static final long NEVER = Long.MIN_VALUE / 2;
    private static final double TICKS_PER_SECOND = 20;

    /**
     * What the configuration says about all of this. Times are in ticks, and what a second gives or takes is meant for a whole one.
     *
     * @param gain        multiplies the light that hits bring back
     * @param idleAfter   how long nothing has to happen until light comes back by itself
     * @param idleGain    how much of it every second
     * @param radiance    whether there is any radiance
     * @param rise        radiance for each light that a skill uses
     * @param fallAfter   how long after a skill the radiance begins to fall
     * @param fall        by how much every second
     * @param middle      from here on skills do more, and the player suffers more
     * @param top         from here on there are no skills for {@code overexposed}
     * @param skillBonus  0.15 for 15 % more
     * @param hurtBonus   0.25 for 25 % more
     * @param cells       how many cells a bloom takes
     * @param cellEvery   the least time between two cells
     * @param afterSwitch how long after a change of form a hit earns a cell
     * @param comboLasts  how long after the last hit the combo is lost
     */
    public record Rules(double gain, int idleAfter, double idleGain, boolean radiance, double rise, int fallAfter, double fall, double middle,
                        double top, double skillBonus, double hurtBonus, int overexposed, int cells, int cellEvery, int afterSwitch, int comboLasts) {
    }

    private double light;
    private double radiance;
    private int bloom;
    private int combo;
    /** Before the first change of form it is as if there had been a skill already: nothing that waits for a change happens. */
    private int skillsSinceSwitch = 1;
    private boolean cellIsOpen;
    private long lastFight = NEVER;
    private long lastHit = NEVER;
    private long lastSkill = NEVER;
    private long lastCell = NEVER;
    private long lastSwitch = NEVER;
    private long blockedUntil = NEVER;

    public double light() {
        return light;
    }

    public double radiance() {
        return radiance;
    }

    /** How many cells are full. */
    public int bloom() {
        return bloom;
    }

    public int combo() {
        return combo;
    }

    /** How many skills there have been since the form was changed. */
    public int skillsSinceSwitch() {
        return skillsSinceSwitch;
    }

    /** Once in every tick. {@code most} is how much light the Illumiarm in the hand holds. */
    public void tick(Rules rules, long now, double most) {
        if (now - lastHit > rules.comboLasts()) {
            combo = 0;
        }
        if (!isFighting(rules, now)) {
            light += rules.idleGain() / TICKS_PER_SECOND;
        }
        light = Math.max(0, Math.min(most, light));
        if (!rules.radiance()) {
            radiance = 0;
        } else if (now - lastSkill >= rules.fallAfter()) {
            radiance = Math.max(0, radiance - rules.fall() / TICKS_PER_SECOND);
        }
        bloom = Math.min(bloom, rules.cells());
    }

    /** The player hits, is hit or uses a skill. */
    public void fight(long now) {
        lastFight = now;
    }

    public boolean isFighting(Rules rules, long now) {
        return now - lastFight < rules.idleAfter();
    }

    /** An attack has hit someone, however many. Returns the combo. */
    public int hit(long now) {
        lastHit = now;
        lastFight = now;
        return ++combo;
    }

    /** What a hit brings back. */
    public void gain(Rules rules, double amount) {
        light += amount * rules.gain();
    }

    /** Gives or takes light, as it is. */
    public void add(double amount) {
        light = Math.max(0, light + amount);
    }

    public void empty() {
        light = 0;
    }

    /** The form is another one now. */
    public void switched(long now) {
        lastSwitch = now;
        skillsSinceSwitch = 0;
        cellIsOpen = true;
    }

    /** Whether a hit earns a cell because the form was changed a moment ago. Each change is good for one. */
    public boolean earnsCell(Rules rules, long now) {
        if (!cellIsOpen || now - lastSwitch > rules.afterSwitch()) {
            return false;
        }
        cellIsOpen = false;
        return true;
    }

    /** Fills cells, unless the last one was filled only a moment ago. */
    public boolean fill(Rules rules, long now, int cells) {
        if (now - lastCell < rules.cellEvery() || bloom >= rules.cells()) {
            return false;
        }
        lastCell = now;
        bloom = Math.min(rules.cells(), bloom + cells);
        return true;
    }

    public boolean canBloom(Rules rules) {
        return bloom >= rules.cells();
    }

    public void bloomed(long now) {
        bloom = 0;
        lastFight = now;
    }

    public boolean isBlocked(long now) {
        return now < blockedUntil;
    }

    /** For how many more ticks there are no skills. */
    public int blockedFor(long now) {
        return (int) Math.max(0, blockedUntil - now);
    }

    public void block(long now, int ticks) {
        blockedUntil = Math.max(blockedUntil, now + ticks);
    }

    /**
     * A skill that is worth {@code cost} light is used; whoever pays for it does that with {@link #add}. Returns whether this makes the
     * radiance reach its top, after which there are no skills for a while.
     */
    public boolean use(Rules rules, long now, double cost) {
        lastSkill = now;
        lastFight = now;
        skillsSinceSwitch++;
        if (!rules.radiance()) {
            return false;
        }
        radiance = Math.min(MOST_RADIANCE, radiance + cost * rules.rise());
        if (radiance < Math.min(rules.top(), MOST_RADIANCE)) {
            return false;
        }
        block(now, rules.overexposed());
        return true;
    }

    /** What the damage of a skill is multiplied by. */
    public double skillFactor(Rules rules) {
        return rules.radiance() && radiance >= rules.middle() ? 1 + rules.skillBonus() : 1;
    }

    /** What the damage that the player takes is multiplied by. */
    public double hurtFactor(Rules rules) {
        return rules.radiance() && radiance >= rules.middle() ? 1 + rules.hurtBonus() : 1;
    }

    /** After death: only the bloom is still there. */
    public void die() {
        light = 0;
        radiance = 0;
        combo = 0;
        blockedUntil = NEVER;
    }
}
