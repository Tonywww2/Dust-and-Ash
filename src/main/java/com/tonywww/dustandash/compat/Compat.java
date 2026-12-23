package com.tonywww.dustandash.compat;

/**
 * The integrations with optional mods. JEI finds {@code platform.compat.jei.DustAndAshJei} by its annotation, and Patchouli
 * and Better Combat only read data files, so none of them has to be started here at the moment.
 */
public final class Compat {
    private Compat() {
    }

    /** Called once by {@code DustAndAsh.init()}, after the content. */
    public static void bootstrap() {
    }
}
