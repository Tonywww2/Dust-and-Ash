package com.tonywww.dustandash.content.illumiarm.part;

import java.util.List;

/**
 * What happens when a target with the mark {@code first} is hit with the element {@code second}.
 *
 * @param keeps    whether the mark stays and gets stronger; otherwise it is used up
 * @param cooldown ticks until the same target can react again
 */
public record Reaction(String id, String first, String second, boolean keeps, int cooldown, List<Deed> effects) implements Part {
    @Override
    public String item() {
        return "";
    }

    public static Reaction read(String id, PartReader in) {
        return new Reaction(id, in.needed("first"), in.needed("second"), in.flag("keeps", false), in.whole("cooldown", 40, 0, 12000), Deed.all(in, "effects"));
    }
}
