package com.tonywww.dustandash.dev;

import com.tonywww.dustandash.dev.gametest.ModGameTests;

/** What only the development environment has: the game tests and, on Forge 1.20.1, the data run. The jar contains none of it. */
public final class Dev {
    private Dev() {
    }

    public static void bootstrap() {
        ModGameTests.register();
    }
}
