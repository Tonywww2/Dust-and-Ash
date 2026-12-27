package com.tonywww.dustandash.content.illumiarm.part;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A petal: whenever something happens, something more happens.
 *
 * @param cost     what it takes of the body's
 * @param cooldown ticks until it can act again
 * @param flower   how it is grown; null if it cannot be
 */
public record Petal(String id, String item, int cost, Deed trigger, int cooldown, List<Deed> effects, @Nullable Flower flower) implements Part {
    /**
     * @param dust         what the lamp flower is fed with, an item or a tag; empty for a petal that takes nothing
     * @param minimumLight the light it takes
     * @param alone        no other lamp flower may be this near
     * @param stageTicks   how long each of its four stages takes
     * @param count        how many petals there are
     * @param seedChance   how often there is a seed, too
     */
    public record Flower(String dust, int minimumLight, int maximumLight, int alone, int stageTicks, int count, double seedChance) {
        public boolean likes(int light) {
            return light >= minimumLight && light <= maximumLight;
        }
    }

    private static final int BRIGHTEST = 15;
    /** Ten minutes for each point of the cost, over four stages. */
    private static final int SECONDS_PER_COST = 150;

    public static Petal read(String id, PartReader in) {
        int cost = in.whole("cost", 1, 0, 1000);
        PartReader flower = in.in("flower");
        return new Petal(id, in.needed("item"), cost, Deed.read(in.in("when")), in.whole("cooldown", 0, 0, 72000), Deed.all(in, "effects"), !in.has("flower") ? null : new Flower(
            flower.text("dust", ""), flower.whole("minimum_light", 0, 0, BRIGHTEST), flower.whole("maximum_light", BRIGHTEST, 0, BRIGHTEST),
            flower.whole("alone", 0, 0, 16), (int) (flower.number("stage_seconds", cost * SECONDS_PER_COST, 0.05, 1000000) * 20),
            flower.whole("count", 1, 1, 64), flower.number("seed_chance", 0.5, 0, 1)));
    }
}
