package com.tonywww.dustandash.content.illumiarm.rules;

import java.util.Collection;

/** What keeps many beams, many targets and a bloom from doing too much. */
public final class HitRules {
    private HitRules() {
    }

    /** Several beams of one attack meet in one target: the strongest counts in full, and only {@code part} of each other one. */
    public static double merged(Collection<Double> beams, double part) {
        double most = beams.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double sum = beams.stream().mapToDouble(Double::doubleValue).sum();
        return most + (sum - most) * part;
    }

    /** What is left of every hit, so that all of them together do not do more than {@code most} times what the hardest one does. */
    public static double groupPart(Collection<Double> hits, double most) {
        double hardest = hits.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double sum = hits.stream().mapToDouble(Double::doubleValue).sum();
        return sum <= hardest * most ? 1 : hardest * most / sum;
    }

    /** What a bloom may still take from a boss that it has already taken {@code done} from. */
    public static double capped(double amount, double done, double maxHealth, double part) {
        return Math.max(0, Math.min(amount, maxHealth * part - done));
    }

    /**
     * Damage in a second of someone who attacks until there is light for a skill and then uses it, over and over.
     *
     * @param attack      damage of an attack
     * @param interval    ticks from one attack to the next
     * @param gain        light that an attack brings back
     * @param skill       damage of a skill
     * @param cost        its light
     * @param skillTakes  the ticks that it takes
     */
    public static double cycle(double attack, double interval, double gain, double skill, double cost, double skillTakes) {
        double attacks = cost / gain;
        return (attacks * attack + skill) * 20 / (attacks * interval + skillTakes);
    }
}
