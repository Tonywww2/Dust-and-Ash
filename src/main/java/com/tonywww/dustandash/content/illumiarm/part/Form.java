package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonObject;

import java.util.List;

/**
 * A form: how the Illumiarm is fought with. The numbers are for the actions that come with the mod; one of another mod finds its own in
 * {@code json}.
 *
 * @param action what does it, see {@code IllumiarmApi.Action}
 * @param melee  whether it is meant for close by, which decides what a mirror does and how much light a hit brings back
 */
public record Form(String id, String item, String action, boolean melee, Attack attack, Skill skill, Bloom bloom, JsonObject json) implements Part {
    /**
     * @param damage   how many times the damage of the body: of the first attack, the second, and so on, and then of the first again
     * @param interval ticks from one to the next
     * @param reach    in blocks
     * @param width    how far beside its middle it still hits: blocks for a beam, degrees for a blade
     * @param targets  how many at once
     * @param light    what an attack that hits brings back
     */
    public record Attack(List<Double> damage, int interval, double reach, double width, int targets, double light) {
    }

    /**
     * @param cost   the light it takes
     * @param charge ticks until it is ready
     */
    public record Skill(double damage, double cost, int charge, double reach, double width, int targets) {
    }

    /**
     * @param damage   of each blow
     * @param interval ticks from one blow to the next
     * @param lasts    ticks until it is over
     */
    public record Bloom(double damage, int interval, int lasts, double reach, double width) {
    }

    private static final int MANY = 100;
    private static final double MOST_DAMAGE = 10000;
    private static final double FARTHEST = 128;
    private static final int LONGEST = 1200;

    /** What {@code IllumiarmApi.Action} gets. */
    public static Form of(JsonObject json) {
        return read("", PartReader.of(json, problem -> { }));
    }

    public static Form read(String id, PartReader in) {
        PartReader attack = in.in("attack");
        PartReader skill = in.in("skill");
        PartReader bloom = in.in("bloom");
        return new Form(id, in.needed("item"), in.needed("action"), in.flag("melee", false),
            new Attack(attack.numbers("damage", List.of(1D), 0, MOST_DAMAGE), attack.whole("interval", 10, 1, LONGEST), attack.number("reach", 4, 0, FARTHEST),
                attack.number("width", 0.2, 0, 360), attack.whole("targets", 1, 1, MANY), attack.number("light", 4, 0, MOST_DAMAGE)),
            new Skill(skill.number("damage", 4, 0, MOST_DAMAGE), skill.number("cost", 30, 0, MOST_DAMAGE), skill.whole("charge", 0, 0, LONGEST),
                skill.number("reach", 4, 0, FARTHEST), skill.number("width", 0.5, 0, FARTHEST), skill.whole("targets", MANY, 1, MANY)),
            new Bloom(bloom.number("damage", 2, 0, MOST_DAMAGE), bloom.whole("interval", 10, 1, LONGEST), bloom.whole("lasts", 60, 1, LONGEST),
                bloom.number("reach", 4, 0, FARTHEST), bloom.number("width", 0.5, 0, FARTHEST)),
            in.json());
    }
}
