package com.tonywww.dustandash.content.reactor.chamber;

/** What a bombardment chamber does, or what it lacks. */
public enum ChamberState {
    EMPTY,
    NO_RECIPE,
    DOSE_TOO_LOW,
    MISSING_ADDITIONS,
    OUTPUT_FULL,
    WAITING_FOR_NEUTRONS,
    WORKING,
    /** An item that keeps neutrons is being filled. */
    CHARGING;

    public static ChamberState byId(int id) {
        ChamberState[] states = values();
        return id >= 0 && id < states.length ? states[id] : EMPTY;
    }
}
