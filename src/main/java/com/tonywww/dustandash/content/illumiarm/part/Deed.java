package com.tonywww.dustandash.content.illumiarm.part;

import com.google.gson.JsonObject;

import java.util.List;

/** A trigger or an effect in a file: its type, and everything that is written about it. */
public record Deed(String type, JsonObject options) {
    static Deed read(PartReader in) {
        return new Deed(in.needed("type"), in.json());
    }

    static List<Deed> all(PartReader in, String name) {
        return in.all(name).stream().map(Deed::read).toList();
    }
}
