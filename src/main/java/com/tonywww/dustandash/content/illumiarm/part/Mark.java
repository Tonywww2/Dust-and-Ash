package com.tonywww.dustandash.content.illumiarm.part;

/**
 * The mark of an element on whoever was hit. All of its numbers are for a strength of 1, and are multiplied by the real one.
 *
 * @param color  that of the element, as 0xRRGGBB
 * @param lasts  in ticks
 * @param armor  the part of the armor that is gone
 * @param heals  what a hit gives back to the one who hits
 * @param slows  the part of the speed that is gone
 * @param delays ticks that have to pass between two attacks of the target
 * @param burns  damage every second
 * @param weighs how many times more the target weighs; what flies sinks
 */
public record Mark(String id, int color, int lasts, double armor, double heals, double slows, double delays, double burns, double weighs) implements Part {
    /** Nothing can be put on an Illumiarm that is a mark. */
    @Override
    public String item() {
        return "";
    }

    public static Mark read(String id, PartReader in) {
        return new Mark(id, in.color("color", 0xFFFFFF), in.whole("lasts", 100, 1, 12000), in.number("armor", 0, 0, 1), in.number("heals", 0, 0, 1000),
            in.number("slows", 0, 0, 1), in.number("delays", 0, 0, 1200), in.number("burns", 0, 0, 1000), in.number("weighs", 0, 0, 20));
    }
}
