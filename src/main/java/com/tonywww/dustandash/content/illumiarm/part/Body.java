package com.tonywww.dustandash.content.illumiarm.part;

/**
 * The body, which everything else is put on.
 *
 * @param style      what its name says about it: {@code balanced} or {@code melee}
 * @param formSlots  how many forms fit
 * @param cost       how much its petals may cost together
 * @param light      how much light it holds
 * @param damage     what every attack is a multiple of
 * @param meleeLight multiplies the light that a hit with a melee form brings back
 * @param steady     whether being hit leaves a charge or a slow blow alone
 */
public record Body(String id, String item, String style, int formSlots, int cost, double light, double damage, double meleeLight,
                   boolean steady) implements Part {
    /** As many as the screen has places for. */
    public static final int MOST_FORMS = 6;

    public static Body read(String id, PartReader in) {
        return new Body(id, in.needed("item"), in.text("style", "balanced"), in.whole("form_slots", 1, 1, MOST_FORMS), in.whole("cost", 4, 0, 1000),
            in.number("light", 100, 1, 100000), in.number("damage", 4, 0, 100000), in.number("melee_light", 1, 0, 100), in.flag("steady", false));
    }
}
