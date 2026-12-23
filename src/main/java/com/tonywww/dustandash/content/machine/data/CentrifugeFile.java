package com.tonywww.dustandash.content.machine.data;

import com.google.gson.JsonObject;

/** A recipe file of the centrifuge: two ingredients, eight outputs. */
public final class CentrifugeFile extends SeparationFile<CentrifugeFile> {
    private final int ticks;

    private CentrifugeFile(int ticks) {
        super("dustandash:centrifuge", 2, 8);
        this.ticks = ticks;
    }

    public static CentrifugeFile centrifuge(int ticks) {
        return new CentrifugeFile(ticks);
    }

    @Override
    protected CentrifugeFile self() {
        return this;
    }

    @Override
    protected void describe(JsonObject json) {
        super.describe(json);
        json.addProperty("tick", ticks);
    }
}
