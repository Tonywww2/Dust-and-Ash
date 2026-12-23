package com.tonywww.dustandash.content.material;

/** What everything else is made of: element dusts, ingots, parts and building blocks. Every content module may use it. */
public final class Materials {
    private Materials() {
    }

    public static void bootstrap() {
        MaterialBlocks.bootstrap();
        ElementItems.bootstrap();
        MaterialItems.bootstrap();
    }
}
