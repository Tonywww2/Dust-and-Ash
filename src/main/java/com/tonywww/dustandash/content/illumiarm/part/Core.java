package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonObject;

/**
 * A core: the element of the light, which leaves its mark on whatever it hits.
 *
 * @param attack   the element of attacks, as the name of a {@link Mark}
 * @param skill    that of skills and blooms
 * @param strength how much of the marks there is: 1 for all of it
 * @param source   where the light for skills comes from, see {@code IllumiarmApi.LightSource}; empty for the light of the player
 */
public record Core(String id, String item, String attack, String skill, double strength, String source, JsonObject json) implements Part {
    public static Core read(String id, PartReader in) {
        String attack = in.needed("attack");
        return new Core(id, in.needed("item"), attack, in.text("skill", attack), in.number("strength", 1, 0, 10), in.text("source", ""), in.json());
    }
}
