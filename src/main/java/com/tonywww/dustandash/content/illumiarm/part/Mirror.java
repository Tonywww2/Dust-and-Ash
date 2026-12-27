package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonObject;

/** A mirror: the way the light goes. It does one thing for forms that shoot and another for those that strike. */
public record Mirror(String id, String item, Ranged ranged, Melee melee, JsonObject json) implements Part {
    /**
     * @param beams       how many there are
     * @param damage      what one of them does of what the only one would
     * @param spread      degrees between two
     * @param pierces     how many more targets each goes through
     * @param slower      multiplies the time from one attack to the next, and that of a charge
     * @param single      only one target is hit, whatever else would let it hit more
     * @param charge      how much more a skill does that is charged as long as possible: 0.8 for 80 %
     * @param chargeTicks how much longer that takes
     */
    public record Ranged(int beams, double damage, double spread, int pierces, double slower, boolean single, double charge, int chargeTicks) {
    }

    /**
     * @param reach      blocks more
     * @param sideBlades how many more on each side
     * @param sideDamage what one of them does of what the blade does
     * @param heavy      how much more the last blow of a series does: 0.8 for 80 %
     * @param heavyTicks how much longer that takes
     */
    public record Melee(double reach, int sideBlades, double sideDamage, double slower, boolean single, double heavy, int heavyTicks) {
    }

    /** Without a mirror. */
    public static final Mirror NONE = new Mirror("", "", new Ranged(1, 1, 0, 0, 1, false, 0, 0), new Melee(0, 0, 0, 1, false, 0, 0), new JsonObject());

    /** What {@code IllumiarmApi.Wielder.mirror} describes. */
    public static Mirror of(JsonObject json) {
        return json.size() == 0 ? NONE : read("", PartReader.of(json, problem -> { }));
    }

    public static Mirror read(String id, PartReader in) {
        PartReader ranged = in.in("ranged");
        PartReader melee = in.in("melee");
        return new Mirror(id, in.needed("item"),
            new Ranged(ranged.whole("beams", 1, 1, 15), ranged.number("damage", 1, 0, 100), ranged.number("spread", 8, 0, 60), ranged.whole("pierces", 0, 0, 100),
                ranged.number("slower", 1, 0.1, 20), ranged.flag("single", false), ranged.number("charge", 0, 0, 100), ranged.whole("charge_ticks", 0, 0, 1200)),
            new Melee(melee.number("reach", 0, -16, 32), melee.whole("side_blades", 0, 0, 5), melee.number("side_damage", 0, 0, 100),
                melee.number("slower", 1, 0.1, 20), melee.flag("single", false), melee.number("heavy", 0, 0, 100), melee.whole("heavy_ticks", 0, 0, 200)),
            in.json());
    }
}
